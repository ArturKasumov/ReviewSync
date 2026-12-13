package io.github.arturkasumov.reviewsync.enums;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitLabMergeRequestStatusTest {

    @ParameterizedTest
    @CsvSource(
        {
                "open, OPEN",
                "close, CLOSE",
                "reopen, REOPEN",
                "update, UPDATE",
                "merge, MERGE",
                "approval, APPROVAL",
                "approved, APPROVED",
                "unapproval, UNAPPROVAL",
                "unapproved, UNAPPROVED",
                "unknown, UNKNOWN"
        }
    )
    void shouldMapToEnum(String value, GitLabMergeRequestStatus expectedStatus) {
        // When
        GitLabMergeRequestStatus result = GitLabMergeRequestStatus.fromValue(value);

        // Then
        assertThat(result).isEqualTo(expectedStatus);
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
        GitLabMergeRequestStatus result = GitLabMergeRequestStatus.fromValue(value);

        // Then
        assertThat(result)
                .isEqualTo(GitLabMergeRequestStatus.UNKNOWN);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n", "\r\n"})
    void shouldRejectBlankValue(String value) {
        // When / Then
        assertThatThrownBy(
                () -> GitLabMergeRequestStatus.fromValue(value)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "Expected a non-blank GitLab merge request action"
                );
    }
}
