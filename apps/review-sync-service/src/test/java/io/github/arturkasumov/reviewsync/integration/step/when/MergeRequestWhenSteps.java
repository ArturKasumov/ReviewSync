package io.github.arturkasumov.reviewsync.integration.step.when;

import io.cucumber.java.en.When;
import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.integration.step.AbstractCucumberSteps;
import io.github.arturkasumov.reviewsync.integration.step.context.MergeRequestScenarioContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;

public class MergeRequestWhenSteps extends AbstractCucumberSteps {

    private final MergeRequestScenarioContext scenario;
    private final String signingToken;

    public MergeRequestWhenSteps(RestTestClient restTestClient,
                                 MergeRequestScenarioContext scenario,
                                 GitLabWebhookProperties gitLab) {
        super(restTestClient);
        this.scenario = scenario;
        this.signingToken = gitLab.signingTokens().get(PROJECT_ID);
    }

    @When("GitLab sends an open webhook for merge request !{int}")
    public void sendOpenWebhook(int mergeRequestNumber) throws GeneralSecurityException {
        byte[] body = """
                      {
                          "object_kind": "merge_request",
                          "project": {"id": %d},
                          "user": {"id": 77, "name": "Test User", "avatar_url": "https://gitlab.example.test/avatar.png"},
                          "object_attributes": {
                              "action": "open",
                              "id": %d, "iid": %d,
                              "title": "Add webhook support",
                              "url": "https://gitlab.example.test/demo/project/-/merge_requests/%d"
                          }
                      }
                      """.formatted(PROJECT_ID, 9000 + mergeRequestNumber, mergeRequestNumber, mergeRequestNumber)
                .getBytes(UTF_8);
        sendWebhook(body);
    }

    private void sendWebhook(byte[] body) throws GeneralSecurityException {
        String deliveryId = UUID.randomUUID().toString();
        String timestamp = Long.toString(Instant.now().getEpochSecond());

        ResponseSpec webhookResponse = getRestTestClient().post()
                .uri(GITLAB_WEBHOOK_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header("webhook-id", deliveryId)
                .header("webhook-timestamp", timestamp)
                .header("webhook-signature", signWebhook(signingToken, deliveryId, timestamp, body))
                .body(body)
                .exchange();

        scenario.setWebhookResponse(webhookResponse);
    }

}
