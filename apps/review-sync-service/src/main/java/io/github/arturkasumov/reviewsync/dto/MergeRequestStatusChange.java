package io.github.arturkasumov.reviewsync.dto;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;

public record MergeRequestStatusChange(
        long projectId,
        long mergeRequestId,
        String title,
        String url,
        String authorName,
        String authorAvatarUrl,
        GitLabMergeRequestStatus status
) {
}
