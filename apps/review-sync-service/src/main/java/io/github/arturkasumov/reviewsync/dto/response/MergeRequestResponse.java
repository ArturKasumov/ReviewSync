package io.github.arturkasumov.reviewsync.dto.response;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;

public record MergeRequestResponse(
        Long id,
        Long projectId,
        Long mergeRequestNumber,
        String title,
        String url,
        String authorName,
        String authorAvatarUrl,
        GitLabMergeRequestStatus status
) {
}
