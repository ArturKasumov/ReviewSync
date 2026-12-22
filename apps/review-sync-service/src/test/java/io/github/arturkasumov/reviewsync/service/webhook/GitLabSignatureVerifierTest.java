package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabDeliveryHeaders;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.exception.GitLabProjectNotConfiguredException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabSignatureException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GitLabSignatureVerifierTest {

    private static final long PROJECT_ID_1 = 1L;
    private static final long PROJECT_ID_2 = 2L;
    private static final long UNKNOWN_PROJECT_ID = 100L;

    private static final String SIGNING_TOKEN_1 = "whsec_dGVzdC1zaWduaW5nLWtleS1mb3ItcHJvamVjdC0xMjM=";
    private static final String SIGNING_TOKEN_2 = "whsec_dGVzdC1zaWduaW5nLWtleS1mb3ItcHJvamVjdC00NTY=";
    private static final String DELIVERY_ID = "test-delivery-550e8400-e29b-41d4-a716-446655440000";
    private static final String INVALID_SIGNATURE = "v1,aW52YWxpZC1zaWduYXR1cmU=";

    private static final byte[] BODY = toBytes("""
                                               {
                                                   "object_kind": "merge_request",
                                                   "project": {
                                                       "id": 1
                                                   },
                                                   "object_attributes": {
                                                       "id": 10,
                                                       "action": "open"
                                                   }
                                               }
                                               """);

    @Mock
    private GitLabWebhookProperties properties;

    private GitLabSignatureVerifier sut;

    @Nested
    class Constructor {

        @Test
        void shouldAcceptValidSigningTokens() {
            // Given
            when(properties.signingTokens()).thenReturn(
                    Map.of(
                            PROJECT_ID_1, SIGNING_TOKEN_1,
                            PROJECT_ID_2, SIGNING_TOKEN_2
                    )
            );

            // When / Then
            assertThatCode(() -> new GitLabSignatureVerifier(properties))
                    .doesNotThrowAnyException();
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                        "",
                        "test-signing-token",
                        "invalid_prefix_dGVzdA==",
                        "whsec_"
                }
        )
        void shouldRejectSigningTokenWithInvalidFormat(String token) {
            // Given
            when(properties.signingTokens()).thenReturn(
                    Map.of(PROJECT_ID_1, token)
            );

            // When / Then
            assertThatThrownBy(() -> new GitLabSignatureVerifier(properties))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must have the form whsec_<base64>");
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                        "whsec_!!!",
                        "whsec_invalid-base64",
                        "whsec_===="
                }
        )
        void shouldRejectSigningTokenWithInvalidBase64(String token) {
            // Given
            when(properties.signingTokens()).thenReturn(
                    Map.of(PROJECT_ID_1, token)
            );

            // When / Then
            assertThatThrownBy(() -> new GitLabSignatureVerifier(properties))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must contain valid base64");
        }
    }

    @Nested
    class ProjectValidation {

        @BeforeEach
        void setUp() {
            when(properties.signingTokens()).thenReturn(
                    Map.of(
                            PROJECT_ID_1, SIGNING_TOKEN_1,
                            PROJECT_ID_2, SIGNING_TOKEN_2
                    )
            );

            sut = new GitLabSignatureVerifier(properties);
        }

        @Test
        void shouldRejectWebhookWithoutProject() {
            // Given
            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(null, headers, BODY))
                    .isInstanceOf(InvalidGitLabWebhookException.class);
        }

        @ParameterizedTest
        @ValueSource(longs = {0L, -1L, -123L})
        void shouldRejectWebhookWithInvalidProjectId(long projectId) {
            // Given
            GitLabProject project = createProject(projectId);
            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabWebhookException.class);
        }

        @Test
        void shouldRejectWebhookWhenProjectIsNotConfigured() {
            // Given
            GitLabProject project = createProject(UNKNOWN_PROJECT_ID);
            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(GitLabProjectNotConfiguredException.class);
        }
    }

    @Nested
    class HeaderValidation {

        @BeforeEach
        void setUp() {
            when(properties.signingTokens()).thenReturn(
                    Map.of(
                            PROJECT_ID_1, SIGNING_TOKEN_1,
                            PROJECT_ID_2, SIGNING_TOKEN_2
                    )
            );

            sut = new GitLabSignatureVerifier(properties);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   ", "\t", "\n"})
        void shouldRejectMissingDeliveryId(String deliveryId) {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            GitLabDeliveryHeaders headers = new GitLabDeliveryHeaders(
                    deliveryId,
                    currentTimestamp(),
                    INVALID_SIGNATURE
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   ", "\t", "\n"})
        void shouldRejectMissingSignature(String signature) {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            GitLabDeliveryHeaders headers = new GitLabDeliveryHeaders(
                    DELIVERY_ID,
                    currentTimestamp(),
                    signature
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }
    }

    @Nested
    class TimestampValidation {

        @BeforeEach
        void setUp() {
            when(properties.signingTokens()).thenReturn(
                    Map.of(
                            PROJECT_ID_1, SIGNING_TOKEN_1,
                            PROJECT_ID_2, SIGNING_TOKEN_2
                    )
            );

            sut = new GitLabSignatureVerifier(properties);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(
                strings = {
                        " ",
                        "invalid-timestamp",
                        "-123",
                        "+123",
                        "123.45",
                        "123abc",
                        "2026-12-09T08:00:00Z",
                        "9223372036854775808",
                        "12345678901234567890"
                }
        )
        void shouldRejectInvalidTimestamp(String timestamp) {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    timestamp,
                    BODY
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @ParameterizedTest
        @ValueSource(longs = {-600L, 600L})
        void shouldRejectTimestampOutsideTolerance(long offsetSeconds) {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            String timestamp = String.valueOf(
                    Instant.now().plusSeconds(offsetSeconds).getEpochSecond()
            );

            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    timestamp,
                    BODY
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @ParameterizedTest
        @ValueSource(longs = {-240L, 0L, 240L})
        void shouldAcceptTimestampWithinTolerance(long offsetSeconds) {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            String timestamp = String.valueOf(
                    Instant.now().plusSeconds(offsetSeconds).getEpochSecond()
            );

            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    timestamp,
                    BODY
            );

            // When / Then
            assertThatCode(() -> sut.verify(project, headers, BODY))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    class SignatureVerification {

        @BeforeEach
        void setUp() {
            when(properties.signingTokens()).thenReturn(
                    Map.of(
                            PROJECT_ID_1, SIGNING_TOKEN_1,
                            PROJECT_ID_2, SIGNING_TOKEN_2
                    )
            );

            sut = new GitLabSignatureVerifier(properties);
        }

        @Test
        void shouldAcceptValidSignature() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);
            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            // When / Then
            assertThatCode(() -> sut.verify(project, headers, BODY))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldRejectInvalidSignature() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            GitLabDeliveryHeaders headers = new GitLabDeliveryHeaders(
                    DELIVERY_ID,
                    currentTimestamp(),
                    INVALID_SIGNATURE
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @Test
        void shouldRejectSignatureCreatedWithAnotherProjectKey() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_2,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @Test
        void shouldRejectSignatureWhenBodyIsModified() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);
            GitLabDeliveryHeaders headers = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            byte[] modifiedBody = toBytes("""
                                          {
                                              "object_kind": "merge_request",
                                              "project": {
                                                  "id": 1
                                              },
                                              "object_attributes": {
                                                  "id": 10,
                                                  "action": "close"
                                              }
                                          }
                                          """);

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, modifiedBody))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @Test
        void shouldRejectSignatureWhenDeliveryIdIsModified() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);
            GitLabDeliveryHeaders originalHeaders = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            GitLabDeliveryHeaders modifiedHeaders = new GitLabDeliveryHeaders(
                    "test-modified-delivery-id",
                    originalHeaders.timestamp(),
                    originalHeaders.signature()
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, modifiedHeaders, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @Test
        void shouldRejectSignatureWhenTimestampIsModified() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);
            GitLabDeliveryHeaders originalHeaders = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            String modifiedTimestamp = String.valueOf(
                    Long.parseLong(originalHeaders.timestamp()) + 10
            );

            GitLabDeliveryHeaders modifiedHeaders = new GitLabDeliveryHeaders(
                    originalHeaders.deliveryId(),
                    modifiedTimestamp,
                    originalHeaders.signature()
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, modifiedHeaders, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @Test
        void shouldAcceptSignatureWhenAtLeastOneSignatureMatches() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);
            GitLabDeliveryHeaders validHeaders = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            GitLabDeliveryHeaders headers = new GitLabDeliveryHeaders(
                    validHeaders.deliveryId(),
                    validHeaders.timestamp(),
                    INVALID_SIGNATURE + " " + validHeaders.signature()
            );

            // When / Then
            assertThatCode(() -> sut.verify(project, headers, BODY))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldRejectSignatureWhenNoneOfSignaturesMatch() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);

            GitLabDeliveryHeaders headers = new GitLabDeliveryHeaders(
                    DELIVERY_ID,
                    currentTimestamp(),
                    INVALID_SIGNATURE + " v1,dGVzdC1pbnZhbGlk"
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }

        @Test
        void shouldRejectSignatureWithUnsupportedVersion() {
            // Given
            GitLabProject project = createProject(PROJECT_ID_1);
            GitLabDeliveryHeaders validHeaders = createSignedHeaders(
                    SIGNING_TOKEN_1,
                    DELIVERY_ID,
                    currentTimestamp(),
                    BODY
            );

            GitLabDeliveryHeaders headers = new GitLabDeliveryHeaders(
                    validHeaders.deliveryId(),
                    validHeaders.timestamp(),
                    validHeaders.signature().replace("v1,", "v2,")
            );

            // When / Then
            assertThatThrownBy(() -> sut.verify(project, headers, BODY))
                    .isInstanceOf(InvalidGitLabSignatureException.class);
        }
    }

    private static GitLabDeliveryHeaders createSignedHeaders(String signingToken,
                                                             String deliveryId,
                                                             String timestamp,
                                                             byte[] body) {
        String signature = sign(
                signingToken,
                deliveryId,
                timestamp,
                body
        );

        return new GitLabDeliveryHeaders(
                deliveryId,
                timestamp,
                signature
        );
    }

    private static String sign(String signingToken,
                               String deliveryId,
                               String timestamp,
                               byte[] body
    ) {
        try {
            byte[] key = Base64.getDecoder()
                    .decode(signingToken.substring("whsec_".length()));

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));

            mac.update(toBytes(deliveryId + "." + timestamp + "."));

            byte[] digest = mac.doFinal(body);

            return "v1," + Base64.getEncoder().encodeToString(digest);
        } catch (GeneralSecurityException exception) {
            throw new AssertionError("Failed to create test signature", exception);
        }
    }

    private static String currentTimestamp() {
        return String.valueOf(Instant.now().getEpochSecond());
    }

    private static byte[] toBytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static GitLabProject createProject(long projectId) {
        return new GitLabProject(projectId, "ReviewSync", "https://gitlab.example.com/team/review-sync");
    }
}
