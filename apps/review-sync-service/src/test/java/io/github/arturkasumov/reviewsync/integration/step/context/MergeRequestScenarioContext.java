package io.github.arturkasumov.reviewsync.integration.step.context;

import io.cucumber.spring.ScenarioScope;
import lombok.Getter;
import lombok.Setter;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@Setter
@Getter
@ScenarioScope
public class MergeRequestScenarioContext {

    private ResponseSpec webhookResponse;
}
