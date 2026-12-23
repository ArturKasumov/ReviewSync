package io.github.arturkasumov.reviewsync.dto;

public record MergeRequestCommentAuthor(
        Long mergeRequestId,
        Long userId
) {
}
