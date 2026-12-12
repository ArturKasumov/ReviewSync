package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GitLabMergeRequestAttributes(
        @NotNull GitLabMergeRequestStatus action,
        @NotNull @Positive @JsonProperty("iid") Long mergeRequestId,
        @NotBlank String title,
        @NotBlank String url
) {
}
