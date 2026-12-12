package io.github.arturkasumov.reviewsync.dto.response;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;

public record MergeRequestResponse(
        long projectId,
        long mergeRequestId,
        String title,
        String url,
        String authorName,
        String authorAvatarUrl,
        GitLabMergeRequestStatus status
) {
}
