package io.github.arturkasumov.reviewsync.dto;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MergeRequestSearchCriteria(
        @NotNull GitLabMergeRequestStatus status,
        @Positive Long authorId,
        @Positive Long reviewerId
) {
}
