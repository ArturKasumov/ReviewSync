package io.github.arturkasumov.reviewsync.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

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
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() > 32) {
            throw new IllegalArgumentException("Reviewer state exceeds 32 characters");
        }
        for (ReviewerState state : values()) {
            if (state.value.equalsIgnoreCase(value)) {
                return state;
            }
        }
        return UNKNOWN;
    }
}
