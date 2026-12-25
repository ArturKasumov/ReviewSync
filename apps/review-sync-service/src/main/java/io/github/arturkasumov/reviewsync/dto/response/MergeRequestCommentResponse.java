package io.github.arturkasumov.reviewsync.dto.response;

import java.time.Instant;

public record MergeRequestCommentResponse(
        Long noteId,
        String discussionId,
        Long authorId,
        String authorName,
        String authorAvatarUrl,
        String body,
        Instant createdAt,
        String filePath,
        Integer oldLine,
        Integer newLine,
        String diff
) {
}
