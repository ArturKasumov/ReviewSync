package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.MergeRequestStatusChange;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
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
    public void handle(GitLabWebhookPayload event) {
        GitLabMergeRequestWebhookPayload payload = (GitLabMergeRequestWebhookPayload) event;
        GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes attributes = payload.objectAttributes();

        switch (attributes.action()) {
            case OPEN, CLOSE -> applyStatus(payload.project().projectId(), attributes, payload.user());
            default -> {
                // The board tracks open and close actions. Other actions intentionally leave it
                // unchanged.
            }
        }
    }

    private void applyStatus(long projectId,
                             GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes attributes,
                             GitLabUser user) {
        mergeRequests.applyStatusChange(
                new MergeRequestStatusChange(
                        projectId,
                        attributes.mergeRequestId(),
                        attributes.title(),
                        attributes.url(),
                        user.name(),
                        user.avatarUrl(),
                        attributes.action()
                )
        );
    }
}
