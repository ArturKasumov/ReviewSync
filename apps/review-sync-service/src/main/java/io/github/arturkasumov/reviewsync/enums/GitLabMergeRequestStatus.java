package io.github.arturkasumov.reviewsync.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

@Getter
public enum GitLabMergeRequestStatus {
    OPEN("open"),
    CLOSE("close"),
    REOPEN("reopen"),
    UPDATE("update"),
    MERGE("merge"),
    APPROVAL("approval"),
    APPROVED("approved"),
    UNAPPROVAL("unapproval"),
    UNAPPROVED("unapproved"),
    UNKNOWN("unknown");

    private final String value;

    GitLabMergeRequestStatus(String value) {
        this.value = value;
    }

    @JsonCreator
    public static GitLabMergeRequestStatus fromValue(String value) {
        if (StringUtils.isEmpty(value)) {
            throw new IllegalArgumentException("Expected a non-empty GitLab merge request action");
        }
        for (GitLabMergeRequestStatus action : values()) {
            if (action.value.equalsIgnoreCase(value)) {
                return action;
            }
        }
        return UNKNOWN;
    }
}
