package io.github.arturkasumov.reviewsync.dto;

import java.time.Instant;

public record CreateMergeRequestCommentData(
        Long id,
        String discussionId,
        String body,
        Instant createdAt,
        MergeRequestData mergeRequest,
        AuthorData author,
        DiffData diff
) {
    public record MergeRequestData(
            Long id,
            Long projectId,
            Long mergeRequestNumber
    ) {
    }

    public record DiffData(
            String filePath,
            Integer oldLine,
            Integer newLine,
            String text
    ) {
    }
}
