package io.github.arturkasumov.reviewsync.dto;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;

public record MergeRequestStatusChange(
        Long projectId,
        Long mergeRequestId,
        String title,
        String url,
        String authorName,
        String authorAvatarUrl,
        GitLabMergeRequestStatus status
) {
}
