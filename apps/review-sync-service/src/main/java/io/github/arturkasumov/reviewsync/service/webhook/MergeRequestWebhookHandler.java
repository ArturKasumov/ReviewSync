package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.MergeRequestStatusChange;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import io.github.arturkasumov.reviewsync.util.WebUrlValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MergeRequestWebhookHandler implements GitLabWebhookHandler {

    private final MergeRequestService mergeRequests;

    @Override
    public String objectKind() {
        return GitLabWebhookObjectKind.MERGE_REQUEST.getValue();
    }

    @Override
    public void handle(GitLabWebhookPayload payload) {
        GitLabMergeRequestAttributes attributes = payload.objectAttributes();

        if (attributes == null || attributes.action() == null) {
            throw new InvalidGitLabWebhookException();
        }

        switch (attributes.action()) {
            case OPEN, CLOSE -> applyStatus(payload.project().projectId(), attributes);
            default -> {
                // The board tracks open and close actions. Other actions intentionally leave it unchanged.
            }
        }
    }

    private void applyStatus(long projectId, GitLabMergeRequestAttributes attributes) {
        if (attributes.mergeRequestId() == null || attributes.mergeRequestId() <= 0) {
            throw new InvalidGitLabWebhookException();
        }
        if (attributes.title() == null) {
            throw new InvalidGitLabWebhookException();
        }
        if (!WebUrlValidator.isValidUrl(attributes.url())) {
            throw new InvalidGitLabWebhookException();
        }
        mergeRequests.applyStatusChange(
                new MergeRequestStatusChange(
                        projectId,
                        attributes.mergeRequestId(),
                        attributes.title(),
                        attributes.url(),
                        attributes.action()));
    }

}
