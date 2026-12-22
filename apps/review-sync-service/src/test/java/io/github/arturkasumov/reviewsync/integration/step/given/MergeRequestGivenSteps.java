package io.github.arturkasumov.reviewsync.integration.step.given;

import io.cucumber.java.en.Given;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import lombok.RequiredArgsConstructor;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor
public class MergeRequestGivenSteps {

    private final MergeRequestRepository mergeRequestRepository;

    @Given("no merge requests exist")
    public void verifyNoMergeRequestsExist() {
        assertThat(mergeRequestRepository.count()).isZero();
    }
}
