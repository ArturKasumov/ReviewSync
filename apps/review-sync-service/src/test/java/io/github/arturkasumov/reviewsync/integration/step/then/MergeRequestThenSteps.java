package io.github.arturkasumov.reviewsync.integration.step.then;

import io.cucumber.java.en.Then;
import io.github.arturkasumov.reviewsync.integration.step.AbstractCucumberSteps;
import io.github.arturkasumov.reviewsync.integration.step.context.MergeRequestScenarioContext;
import org.springframework.test.web.servlet.client.RestTestClient;

public class MergeRequestThenSteps extends AbstractCucumberSteps {

    private final MergeRequestScenarioContext scenario;

    public MergeRequestThenSteps(RestTestClient restTestClient,
                                 MergeRequestScenarioContext scenario) {
        super(restTestClient);
        this.scenario = scenario;
    }

    @Then("the webhook is accepted")
    public void verifyWebhookAccepted() {
        scenario.getWebhookResponse().expectStatus().isAccepted();
    }

    @Then("the only open merge request is !{int} titled {string}")
    public void verifyOpenMergeRequest(int mergeRequestNumber, String title) {
        getRestTestClient().get()
                .uri(
                        builder -> builder.path(MERGE_REQUESTS_PATH)
                                .queryParam("status", "OPEN")
                                .build()
                )
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.mergeRequests.length()").isEqualTo(1)
                .jsonPath("$.mergeRequests[0].id").isEqualTo(9000 + mergeRequestNumber)
                .jsonPath("$.mergeRequests[0].mergeRequestId").doesNotHaveJsonPath()
                .jsonPath("$.mergeRequests[0].mergeRequestNumber").isEqualTo(mergeRequestNumber)
                .jsonPath("$.mergeRequests[0].title").isEqualTo(title)
                .jsonPath("$.mergeRequests[0].status").isEqualTo("OPEN");
    }
}
