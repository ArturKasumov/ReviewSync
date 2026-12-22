package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GitLabUser(
        @NotNull @Positive Long id,
        @NotBlank String name,
        @JsonProperty("avatar_url") String avatarUrl
) {
}
