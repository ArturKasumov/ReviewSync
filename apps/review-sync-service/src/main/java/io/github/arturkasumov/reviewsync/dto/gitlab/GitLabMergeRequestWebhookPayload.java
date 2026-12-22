package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GitLabMergeRequestWebhookPayload(
        @NotBlank @JsonProperty("object_kind") String objectKind,
        @NotNull @Valid GitLabProject project,
        @NotNull @Valid GitLabUser user,
        @NotNull @Valid @JsonProperty("object_attributes") GitLabMergeRequestAttributes objectAttributes
) implements GitLabWebhookPayload {

    public record GitLabMergeRequestAttributes(
            @NotNull GitLabMergeRequestStatus action,
            @NotNull @Positive Long id,
            @NotNull @Positive @JsonProperty("iid") Long mergeRequestNumber,
            @NotBlank String title,
            @NotBlank String url
    ) {
    }
}
