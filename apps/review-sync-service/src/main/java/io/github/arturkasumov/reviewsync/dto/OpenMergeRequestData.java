package io.github.arturkasumov.reviewsync.dto;

import java.util.List;

public record OpenMergeRequestData(
        Long id,
        Long mergeRequestNumber,
        String title,
        String url,
        ProjectData project,
        UserData author,
        List<ReviewerData> reviewers
) {
}
