package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GitLabProject(
        @NotNull @Positive @JsonProperty("id") Long projectId,
        String name,
        @JsonProperty("web_url") String url
) {
}
