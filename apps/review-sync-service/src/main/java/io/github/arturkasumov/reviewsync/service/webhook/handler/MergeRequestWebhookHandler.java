package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestMapper;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MergeRequestWebhookHandler implements GitLabWebhookHandler {

    private final MergeRequestService mergeRequestService;
    private final MergeRequestMapper mergeRequestMapper;

    @Override
    public String objectKind() {
        return GitLabWebhookObjectKind.MERGE_REQUEST.getValue();
    }

    @Override
    public void handle(GitLabWebhookPayload event) {
        GitLabMergeRequestWebhookPayload payload = (GitLabMergeRequestWebhookPayload) event;
        GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes attributes = payload.objectAttributes();

        switch (attributes.action()) {
            case OPEN -> mergeRequestService.openMergeRequest(mergeRequestMapper.toOpenMergeRequestData(payload));
            case CLOSE -> mergeRequestService.closeMergeRequest(attributes.id());
            case MERGE -> mergeRequestService.mergeMergeRequest(attributes.id());
            case UPDATE, APPROVAL, APPROVED, UNAPPROVAL, UNAPPROVED -> {
                if (payload.reviewers() != null) {
                    mergeRequestService.updateReviewers(
                            payload.project().projectId(), attributes.id(),
                            mergeRequestMapper.toReviewerData(payload.reviewers())
                    );
                }
            }
            default -> {
                // Ignore unsupported actions.
            }
        }
    }
}
