package io.github.arturkasumov.reviewsync.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Getter
@RequiredArgsConstructor
public enum ReviewerState {
    UNREVIEWED("unreviewed"),
    REVIEW_STARTED("review_started"),
    REVIEWED("reviewed"),
    REQUESTED_CHANGES("requested_changes"),
    APPROVED("approved"),
    UNAPPROVED("unapproved"),
    REVIEW_FAILED("review_failed"),
    UNKNOWN("unknown");

    @JsonValue
    private final String value;

    @JsonCreator
    public static ReviewerState fromValue(String value) {
        if (StringUtils.isBlank(value)) {
            throw new IllegalArgumentException("Expected a non-blank GitLab reviewer state");
        }
        for (ReviewerState state : values()) {
            if (state.value.equalsIgnoreCase(value)) {
                return state;
            }
        }
        return UNKNOWN;
    }
}
