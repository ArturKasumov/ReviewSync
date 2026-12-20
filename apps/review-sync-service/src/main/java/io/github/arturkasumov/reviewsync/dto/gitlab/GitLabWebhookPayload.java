package io.github.arturkasumov.reviewsync.dto.gitlab;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "object_kind",
        visible = true
)
@JsonSubTypes(
    {
            @JsonSubTypes.Type(
                    value = GitLabMergeRequestWebhookPayload.class,
                    name = "merge_request"
            ),
            @JsonSubTypes.Type(
                    value = GitLabNoteWebhookPayload.class,
                    name = "note"
            )
    }
)
public interface GitLabWebhookPayload {
    String objectKind();

    GitLabProject project();
}
