package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record GitLabMergeRequestWebhookPayload(
        @NotBlank @JsonProperty("object_kind") String objectKind,
        @NotNull @Valid GitLabProject project,
        @NotNull @Valid GitLabUser user,
        @NotNull @Valid @JsonProperty("object_attributes") GitLabMergeRequestAttributes objectAttributes
) implements GitLabWebhookPayload {
}
