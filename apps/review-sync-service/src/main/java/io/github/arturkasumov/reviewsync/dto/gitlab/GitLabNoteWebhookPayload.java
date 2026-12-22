package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record GitLabNoteWebhookPayload(
        @NotBlank @JsonProperty("object_kind") String objectKind,
        @NotNull @Valid GitLabProject project,
        @NotNull @Valid GitLabUser user,
        @NotNull @Valid @JsonProperty("object_attributes") NoteAttributes objectAttributes,
        @NotNull @Valid @JsonProperty("merge_request") MergeRequestReference mergeRequest
) implements GitLabWebhookPayload {

    public record NoteAttributes(
            @NotNull @Positive Long id,
            @NotBlank @JsonProperty("noteable_type") String noteableType,
            @NotBlank String action,
            @NotBlank @JsonProperty("note") String body,
            @NotNull @Positive @JsonProperty("author_id") Long authorId,
            @NotBlank @JsonProperty("discussion_id") String discussionId,
            @NotNull @JsonProperty("created_at") Instant createdAt,
            @NotNull Boolean system,
            @JsonProperty("line_code") String lineCode,
            Position position,
            @JsonProperty("original_position") Position originalPosition,
            @JsonProperty("st_diff") Diff diff
    ) {
    }

    public record Position(
            @JsonProperty("old_path") String oldPath,
            @JsonProperty("new_path") String newPath,
            @JsonProperty("old_line") Integer oldLine,
            @JsonProperty("new_line") Integer newLine
    ) {
    }

    public record Diff(
            @JsonProperty("old_path") String oldPath,
            @JsonProperty("new_path") String newPath,
            String diff
    ) {
    }

    public record MergeRequestReference(
            @NotNull @Positive Long id,
            @NotNull @Positive @JsonProperty("iid") Long mergeRequestNumber
    ) {
    }
}
