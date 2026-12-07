package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitLabWebhookPayload(
        @JsonProperty("object_kind") String objectKind,
        Project project,
        @JsonProperty("object_attributes") GitLabMergeRequestAttributes objectAttributes) {

    public record Project(@JsonProperty("id") Long projectId) {
    }
}
