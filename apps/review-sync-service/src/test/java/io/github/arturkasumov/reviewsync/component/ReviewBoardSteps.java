package io.github.arturkasumov.reviewsync.component;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

public class ReviewBoardSteps {

    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final BoardClient client;

    private HttpResponse<String> deliveryResponse;
    private HttpResponse<String> listResponse;
    private SseSubscription subscription;

    @Autowired
    public ReviewBoardSteps(JdbcTemplate jdbc, JsonMapper json, @LocalServerPort int port) {
        this.jdbc = jdbc;
        this.json = json;
        this.client = new BoardClient("http://127.0.0.1:" + port, json);
    }

    @Before
    public void clearMergeRequests() {
        jdbc.update("DELETE FROM merge_request");
    }

    @After
    public void closeClient() throws IOException {
        try (client) {
            disconnectBoard();
        }
    }

    @Given("the board has a live connection")
    public void connectBoardAndAwaitReady() throws IOException, InterruptedException {
        connectBoard();
        expectReady();
    }

    @Given("an open request {long} titled {string}")
    public void createOpenRequest(long mergeRequestId, String title) throws IOException, InterruptedException {
        deliverMergeRequest("open", mergeRequestId, title);
        expectWebhookStatus(202);
    }

    @Given("the project has open requests {long} through {long}")
    public void createOpenRequests(long first, long last) {
        jdbc.batchUpdate("""
                INSERT INTO merge_request (project_id, merge_request_id, title, url, status)
                VALUES (123, ?, ?, ?, 'OPEN')
                """, LongStream.rangeClosed(first, last)
                .mapToObj(mergeRequestId -> new Object[]{mergeRequestId, "Request " + mergeRequestId, urlFor(mergeRequestId)}).toList());
    }

    @Given("a closed request {long}")
    public void createClosedRequest(long mergeRequestId) throws IOException, InterruptedException {
        deliverMergeRequest("close", mergeRequestId, "Closed request");
        expectWebhookStatus(202);
    }

    @Given("PostgreSQL will reject the next request at commit")
    public void rejectNextCommit() {
        jdbc.execute("""
                CREATE FUNCTION reject_review_board_commit() RETURNS trigger
                LANGUAGE plpgsql AS $$
                BEGIN
                    RAISE EXCEPTION 'Test failure during commit';
                END
                $$
                """);
        jdbc.execute("""
                CREATE CONSTRAINT TRIGGER reject_review_board_commit
                AFTER INSERT ON merge_request DEFERRABLE INITIALLY DEFERRED
                FOR EACH ROW EXECUTE FUNCTION reject_review_board_commit()
                """);
    }

    @After("@commit_failure")
    public void removeCommitFailureFixture() {
        jdbc.execute("DROP TRIGGER IF EXISTS reject_review_board_commit ON merge_request");
        jdbc.execute("DROP FUNCTION IF EXISTS reject_review_board_commit()");
    }

    @When("GitLab sends {string} for request {long} titled {string}")
    public void deliverMergeRequest(String action, long mergeRequestId, String title) throws IOException, InterruptedException {
        deliverMergeRequestAt(action, mergeRequestId, title, urlFor(mergeRequestId));
    }

    @When("GitLab sends {string} for request {long} titled {string} at {string}")
    public void deliverMergeRequestAt(String action, long mergeRequestId, String title, String url)
            throws IOException, InterruptedException {
        deliveryResponse = client.sendMergeRequest(action, mergeRequestId, title, url);
    }

    @When("GitLab sends this signed payload:")
    public void deliverSignedPayload(String payload) throws IOException, InterruptedException {
        deliveryResponse = client.sendSigned(payload);
    }

    @When("GitLab sends this payload signed with the second project's token:")
    public void deliverSecondProjectPayload(String payload) throws IOException, InterruptedException {
        deliveryResponse = client.sendSigned(payload, ReviewBoardTestContext.OTHER_PROJECT_SIGNING_TOKEN);
    }

    @When("GitLab sends this payload with X-Gitlab-Token only:")
    public void deliverSecretTokenOnly(String payload) throws IOException, InterruptedException {
        deliveryResponse = client.sendWithSecretTokenOnly(payload);
    }

    @When("the board disconnects")
    public void disconnectBoard() throws IOException {
        if (subscription != null) {
            subscription.close();
            subscription = null;
        }
    }

    @When("the board reconnects")
    public void connectBoard() throws IOException, InterruptedException {
        subscription = client.connect();
    }

    @When("the client requests page {int} of the {string} list")
    public void requestPage(int page, String state) throws IOException, InterruptedException {
        listResponse = client.getMergeRequests(state, page, 25);
    }

    @When("the client requests page {int} of the {string} list with size {int}")
    public void requestPageWithSize(int page, String state, int size) throws IOException, InterruptedException {
        listResponse = client.getMergeRequests(state, page, size);
    }

    @Then("the webhook returns {int}")
    public void expectWebhookStatus(int status) {
        assertThat(deliveryResponse.statusCode()).as("Webhook response: %s", deliveryResponse.body()).isEqualTo(status);
    }

    @Then("the webhook returns error code {string} with reason {string} and no field errors")
    public void expectWebhookError(String code, String reason) {
        JsonNode body = json.readTree(deliveryResponse.body());
        assertThat(body.path("code").asString()).isEqualTo(code);
        assertThat(body.path("message").asString()).isNotBlank();
        assertThat(body.has("details")).isFalse();
        assertThat(body.path("reason").asString()).isEqualTo(reason);
    }

    @Then("the list returns {int}")
    public void expectListStatus(int status) {
        assertThat(listResponse.statusCode()).as("List response: %s", listResponse.body()).isEqualTo(status);
    }

    @Then("the board receives a change notification")
    public void expectBoardChange() throws InterruptedException {
        assertThat(subscription.nextEvent()).isEqualTo("merge_request_status_changed");
    }

    @Then("the board receives no change notification")
    public void expectNoBoardChange() throws InterruptedException {
        assertThat(subscription.nextEvent()).isNull();
    }

    @Then("the board receives a ready event")
    public void expectReady() throws InterruptedException {
        assertThat(subscription.nextEvent()).isEqualTo("ready");
    }

    @Then("the {string} list contains request {long} titled {string} at {string}")
    public void expectSingleRequest(String state, long mergeRequestId, String title, String url)
            throws IOException, InterruptedException {
        requestPage(0, state);
        MergeRequestPageResponse page = readPage();
        assertThat(page.mergeRequests()).containsExactly(
                new MergeRequestResponse(123, mergeRequestId, title, url, GitLabMergeRequestStatus.valueOf(state)));
        assertThat(page.hasNextPage()).isFalse();
    }

    @Then("the opened list contains request {long} from projects {long} and {long} in that order")
    public void expectRequestsFromBothProjects(long mergeRequestId, long firstProjectId, long secondProjectId)
            throws IOException, InterruptedException {
        requestPage(0, "OPEN");
        MergeRequestPageResponse page = readPage();
        assertThat(page.mergeRequests()).extracting(MergeRequestResponse::projectId)
                .containsExactly(firstProjectId, secondProjectId);
        assertThat(page.mergeRequests()).extracting(MergeRequestResponse::mergeRequestId).containsExactly(mergeRequestId, mergeRequestId);
    }

    @Then("the {string} list contains only request {long} from project {long}")
    public void expectRequestFromProject(String state, long mergeRequestId, long projectId)
            throws IOException, InterruptedException {
        requestPage(0, state);
        assertThat(readPage().mergeRequests()).singleElement().satisfies(item -> {
            assertThat(item.mergeRequestId()).isEqualTo(mergeRequestId);
            assertThat(item.projectId()).isEqualTo(projectId);
        });
    }

    @Then("the {string} list is empty")
    public void expectEmptyList(String state) throws IOException, InterruptedException {
        requestPage(0, state);
        MergeRequestPageResponse page = readPage();
        assertThat(page.mergeRequests()).isEmpty();
        assertThat(page.hasNextPage()).isFalse();
    }

    @Then("^the page contains (\\d+) requests from (\\d+) through (\\d+) with (more|no more) results$")
    public void expectPage(int size, long first, long last, String moreResults) {
        MergeRequestPageResponse page = readPage();
        List<Long> expectedMergeRequestIds = LongStream.rangeClosed(last, first).map(mergeRequestId -> first + last - mergeRequestId).boxed().toList();
        assertThat(page.mergeRequests())
                .hasSize(size)
                .extracting(MergeRequestResponse::mergeRequestId)
                .containsExactlyElementsOf(expectedMergeRequestIds);
        assertThat(page.hasNextPage()).isEqualTo("more".equals(moreResults));
    }

    private MergeRequestPageResponse readPage() {
        expectListStatus(200);
        return json.readValue(listResponse.body(), MergeRequestPageResponse.class);
    }

    private static String urlFor(long mergeRequestId) {
        return "https://gitlab.example.com/team/demo/-/merge_requests/" + mergeRequestId;
    }
}
