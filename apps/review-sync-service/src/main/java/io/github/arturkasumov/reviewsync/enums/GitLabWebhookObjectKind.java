package io.github.arturkasumov.reviewsync.enums;

import lombok.Getter;

@Getter
public enum GitLabWebhookObjectKind {
    MERGE_REQUEST("merge_request"),
    NOTE("note");

    private final String value;

    GitLabWebhookObjectKind(String value) {
        this.value = value;
    }
}
