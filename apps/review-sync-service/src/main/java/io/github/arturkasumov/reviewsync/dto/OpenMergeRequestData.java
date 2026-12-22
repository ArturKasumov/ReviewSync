package io.github.arturkasumov.reviewsync.dto;

public record OpenMergeRequestData(
        Long id,
        Long mergeRequestNumber,
        String title,
        String url,
        ProjectData project,
        AuthorData author
) {
    public record ProjectData(
            Long id,
            String name,
            String url
    ) {
    }
}
