package io.github.arturkasumov.reviewsync.dto.response;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;

public record MergeRequestResponse(
        Long projectId,
        Long mergeRequestId,
        String title,
        String url,
        String authorName,
        String authorAvatarUrl,
        GitLabMergeRequestStatus status
) {
}
