package io.github.arturkasumov.reviewsync.dto.response;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;

import java.util.List;

public record MergeRequestResponse(
        Long id,
        Long projectId,
        String projectName,
        Long mergeRequestNumber,
        String title,
        String url,
        String authorName,
        String authorAvatarUrl,
        GitLabMergeRequestStatus status,
        List<ReviewerResponse> reviewers
) {
    public record ReviewerResponse(
            Long id,
            String name,
            String avatarUrl,
            ReviewerState state,
            boolean hasComments
    ) {
    }
}
