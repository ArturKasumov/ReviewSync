package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.exception.MalformedGitLabWebhookException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.exc.InvalidDefinitionException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.type.LogicalType;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitLabWebhookPayloadReaderTest {

    private GitLabWebhookPayloadReader sut;

    @BeforeEach
    void setUp() {
        JsonMapper mapper = JsonMapper.builder()
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .disable(
                        DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                        DeserializationFeature.ACCEPT_FLOAT_AS_INT
                )
                .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .withCoercionConfig(
                        LogicalType.Textual, coercion -> coercion
                                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail)
                )
                .build();

        sut = new GitLabWebhookPayloadReader(mapper);
    }

    @Test
    void shouldReadNoteWebhook() {
        // Given
        byte[] body = toBytes("""
                              {
                                "object_kind": "note",
                                "project": {
                                  "id": 123
                                },
                                "user": {
                                  "id": 2,
                                  "name": "Reviewer"
                                },
                                "object_attributes": {
                                  "id": 100,
                                  "noteable_type": "MergeRequest",
                                  "action": "create",
                                  "note": "Fix validation",
                                  "author_id": 2,
                                  "discussion_id": "discussion-123",
                                  "created_at": "2026-12-20T08:30:00Z",
                                  "system": false
                                },
                                "merge_request": {
                                  "id": 9042,
                                  "iid": 42
                                }
                              }
                              """);

        // When
        GitLabWebhookPayload event = sut.readPayload(body, GitLabWebhookPayload.class);

        // Then
        assertThat(event).isInstanceOfSatisfying(
                GitLabNoteWebhookPayload.class,
                note -> {
                    assertThat(note.project().projectId()).isEqualTo(123L);
                    assertThat(note.user().id()).isEqualTo(2L);
                    assertThat(note.objectAttributes().id()).isEqualTo(100L);
                    assertThat(note.objectAttributes().discussionId()).isEqualTo("discussion-123");
                    assertThat(note.mergeRequest().id()).isEqualTo(9042L);
                    assertThat(note.mergeRequest().mergeRequestNumber()).isEqualTo(42L);
                }
        );
    }

    @Nested
    class ValidPayload {

        @Test
        void shouldDeserializeValidPayload() {
            // Given
            byte[] body = toBytes("""
                                  {
                                      "id": 123,
                                      "title": "Add new feature"
                                  }
                                  """);

            // When
            TestPayload payload = sut.readPayload(body, TestPayload.class);

            // Then
            assertThat(payload).isEqualTo(
                    new TestPayload(123L, "Add new feature")
            );
        }

        @Test
        void shouldIgnoreUnknownFields() {
            // Given
            byte[] body = toBytes("""
                                  {
                                      "id": 123,
                                      "title": "Add new feature",
                                      "unknownField": "unknown value"
                                  }
                                  """);

            // When
            TestPayload payload = sut.readPayload(body, TestPayload.class);

            // Then
            assertThat(payload).isEqualTo(
                    new TestPayload(123L, "Add new feature")
            );
        }
    }

    @Nested
    class InvalidPayload {

        @ParameterizedTest
        @EmptySource
        @ValueSource(strings = {"null", "   "})
        void shouldRejectPayloadWithoutJsonValue(String payload) {
            // Given
            byte[] body = toBytes(payload);

            // When / Then
            assertThatThrownBy(
                    () -> sut.readPayload(body, TestPayload.class)
            ).isInstanceOf(InvalidGitLabWebhookException.class);
        }
    }

    @Nested
    class MalformedPayload {

        @ParameterizedTest
        @ValueSource(
                strings = {
                        """
                        {
                            "id": 123,
                            "title":
                        """,
                        """
                        {
                            "id": 123,
                            "id": 456,
                            "title": "Add new feature"
                        }
                        """,
                        """
                        {
                            "id": 123,
                            "title": "Add new feature"
                        }
                        {
                            "id": 456
                        }
                        """
                }
        )
        void shouldRejectMalformedJson(String payload) {
            // Given
            byte[] body = toBytes(payload);

            // When / Then
            assertThatThrownBy(
                    () -> sut.readPayload(body, TestPayload.class)
            ).isInstanceOf(MalformedGitLabWebhookException.class);
        }
    }

    @Nested
    class DeserializationFailure {

        @ParameterizedTest
        @ValueSource(
                strings = {
                        """
                        {
                            "id": "invalid-id",
                            "title": "Add new feature"
                        }
                        """,
                        """
                        [
                            {
                                "id": 123,
                                "title": "Add new feature"
                            }
                        ]
                        """,
                        """
                        {
                            "id": 9223372036854775808,
                            "title": "Add new feature"
                        }
                        """
                }
        )
        void shouldRejectPayloadThatCannotBeDeserialized(String payload) {
            // Given
            byte[] body = toBytes(payload);

            // When / Then
            assertThatThrownBy(
                    () -> sut.readPayload(body, TestPayload.class)
            ).isInstanceOf(MalformedGitLabWebhookException.class);
        }

        @Test
        void shouldPropagateInvalidDefinitionException() {
            // Given
            byte[] body = toBytes("""
                                  {
                                      "id": 123
                                  }
                                  """);

            // When / Then
            assertThatThrownBy(
                    () -> sut.readPayload(body, UnsupportedPayload.class)
            ).isInstanceOf(InvalidDefinitionException.class);
        }
    }

    private static byte[] toBytes(String body) {
        return body.getBytes(StandardCharsets.UTF_8);
    }

    record TestPayload(
            long id,
            String title
    ) {
    }

    interface UnsupportedPayload {
    }
}
