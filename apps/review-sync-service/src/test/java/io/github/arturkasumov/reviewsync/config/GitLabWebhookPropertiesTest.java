package io.github.arturkasumov.reviewsync.config;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitLabWebhookPropertiesTest {

    private static final long FIRST_PROJECT_ID = 123L;
    private static final long SECOND_PROJECT_ID = 456L;

    private static final String FIRST_SIGNING_TOKEN = "whsec_test_first_project";

    private static final String SECOND_SIGNING_TOKEN = "whsec_test_second_project";

    @Nested
    class Constructor {

        @Test
        void shouldCreatePropertiesWhenSigningTokensAreValid() {
            // Given
            Map<Long, String> signingTokens = Map.of(
                    FIRST_PROJECT_ID, FIRST_SIGNING_TOKEN,
                    SECOND_PROJECT_ID, SECOND_SIGNING_TOKEN
            );

            // When
            GitLabWebhookProperties sut = new GitLabWebhookProperties(signingTokens);

            // Then
            assertThat(sut.signingTokens())
                    .containsExactlyInAnyOrderEntriesOf(signingTokens);
        }

        @ParameterizedTest
        @NullAndEmptySource
        void shouldRejectMissingSigningTokens(Map<Long, String> signingTokens) {
            // When / Then
            assertThatThrownBy(() -> new GitLabWebhookProperties(signingTokens))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage(
                            "Configure review-sync.gitlab.signing-tokens for at least one project"
                    );
        }

        @ParameterizedTest
        @ValueSource(longs = {0L, -1L, -123L})
        void shouldRejectNonPositiveProjectId(long projectId) {
            // Given
            Map<Long, String> signingTokens = Map.of(projectId, FIRST_SIGNING_TOKEN);

            // When / Then
            assertThatThrownBy(() -> new GitLabWebhookProperties(signingTokens))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage(
                            "Configured GitLab project IDs must be positive"
                    );
        }

        @Test
        void shouldRejectConfigurationWhenOneProjectIdIsInvalid() {
            // Given
            Map<Long, String> signingTokens = Map.of(
                    FIRST_PROJECT_ID, FIRST_SIGNING_TOKEN,
                    -1L, SECOND_SIGNING_TOKEN
            );

            // When / Then
            assertThatThrownBy(() -> new GitLabWebhookProperties(signingTokens))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage(
                            "Configured GitLab project IDs must be positive"
                    );
        }
    }

    @Nested
    class SigningTokensConverter {

        private final GitLabWebhookProperties.SigningTokensConverter sut = new GitLabWebhookProperties.SigningTokensConverter();

        @Test
        void shouldConvertJsonToSigningTokens() {
            // Given
            String source = """
                            {
                                "123": "whsec_test_first_project",
                                "456": "whsec_test_second_project"
                            }
                            """;

            // When
            Map<Long, String> result = sut.convert(source);

            // Then
            assertThat(result)
                    .containsExactlyInAnyOrderEntriesOf(
                            Map.of(
                                    FIRST_PROJECT_ID, FIRST_SIGNING_TOKEN,
                                    SECOND_PROJECT_ID, SECOND_SIGNING_TOKEN
                            )
                    );
        }

        @Test
        void shouldReturnEmptyMapWhenJsonObjectIsEmpty() {
            // Given
            String source = "{}";

            // When
            Map<Long, String> result = sut.convert(source);

            // Then
            assertThat(result).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                        "",
                        "   ",
                        "invalid-json",
                        "{\"123\":",
                        "[]",
                        "\"whsec_test_project\"",
                        "{\"invalid\": \"whsec_test_project\"}",
                        "{\"9223372036854775808\": \"whsec_test_project\"}",
                        "{\"123\": {\"token\": \"whsec_test_project\"}}"
                }
        )
        void shouldRejectInvalidSigningTokensConfiguration(String source) {
            // When / Then
            assertThatThrownBy(() -> sut.convert(source))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage(
                            "Invalid GitLab signing tokens configuration"
                    )
                    .hasCauseInstanceOf(JacksonException.class);
        }
    }
}
