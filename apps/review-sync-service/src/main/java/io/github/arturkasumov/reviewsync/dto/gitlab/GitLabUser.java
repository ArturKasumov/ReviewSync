package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record GitLabUser(
        @NotBlank String name,
        @NotBlank @JsonProperty("avatar_url") String avatarUrl
) {
}
