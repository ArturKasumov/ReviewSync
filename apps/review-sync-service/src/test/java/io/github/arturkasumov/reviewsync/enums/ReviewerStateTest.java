package io.github.arturkasumov.reviewsync.enums;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewerStateTest {

    @ParameterizedTest
    @CsvSource(
        {
                "unreviewed, UNREVIEWED",
                "review_started, REVIEW_STARTED",
                "reviewed, REVIEWED",
                "requested_changes, REQUESTED_CHANGES",
                "approved, APPROVED",
                "unapproved, UNAPPROVED",
                "review_failed, REVIEW_FAILED",
                "unknown, UNKNOWN"
        }
    )
    void shouldMapToEnum(String value, ReviewerState expectedState) {
        // When
        ReviewerState result = ReviewerState.fromValue(value);

        // Then
        assertThat(result).isEqualTo(expectedState);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                    "unsupported",
                    "deleted",
                    "created",
                    "123"
            }
    )
    void shouldReturnUnknownWhenValueIsNotRecognized(String value) {
        // When
        ReviewerState result = ReviewerState.fromValue(value);

        // Then
        assertThat(result)
                .isEqualTo(ReviewerState.UNKNOWN);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n", "\r\n"})
    void shouldRejectBlankValue(String value) {
        // When / Then
        assertThatThrownBy(
                () -> ReviewerState.fromValue(value)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "Expected a non-blank GitLab reviewer state"
                );
    }
}
