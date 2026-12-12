package io.github.arturkasumov.reviewsync.controller.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;
import io.github.arturkasumov.reviewsync.exception.GitLabProjectNotConfiguredException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabSignatureException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.exception.ReviewSyncException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler sut = new GlobalExceptionHandler();

    @Nested
    class HandleReviewSyncException {

        @ParameterizedTest
        @MethodSource("exceptions")
        void shouldReturnResponseAccordingToErrorCode(ReviewSyncException exception,
                                                      ErrorCode expectedErrorCode,
                                                      HttpStatus expectedStatusCode) {
            // When
            ResponseEntity<ReviewSyncApiError> result = sut.handleReviewSyncException(exception);

            // Then
            assertThat(result.getStatusCode())
                    .isEqualTo(expectedStatusCode);

            assertThat(result.getBody())
                    .usingRecursiveComparison()
                    .isEqualTo(new ReviewSyncApiError(expectedErrorCode));
        }

        static Stream<Arguments> exceptions() {
            return Stream.of(
                    Arguments.of(
                            new InvalidGitLabWebhookException(),
                            ErrorCode.INVALID_REQUEST,
                            HttpStatus.BAD_REQUEST
                    ),
                    Arguments.of(
                            new InvalidGitLabSignatureException(),
                            ErrorCode.INVALID_GITLAB_SIGNATURE,
                            HttpStatus.UNAUTHORIZED
                    ),
                    Arguments.of(
                            new GitLabProjectNotConfiguredException(),
                            ErrorCode.GITLAB_PROJECT_NOT_CONFIGURED,
                            HttpStatus.FORBIDDEN
                    )
            );
        }
    }

    @Nested
    class HandleInvalidRequest {

        @Test
        void shouldReturnBadRequest() {
            // When
            ResponseEntity<ReviewSyncApiError> result = sut.handleInvalidRequest();

            // Then
            assertThat(result.getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);

            assertThat(result.getBody())
                    .usingRecursiveComparison()
                    .isEqualTo(
                            new ReviewSyncApiError(
                                    ErrorCode.INVALID_REQUEST
                            )
                    );
        }
    }

    @Nested
    class HandleMethodValidationException {

        @Test
        void shouldReturnBadRequestWhenMethodArgumentsAreInvalid() {
            // Given
            HandlerMethodValidationException exception = mock(HandlerMethodValidationException.class);

            when(exception.isForReturnValue()).thenReturn(false);

            // When
            ResponseEntity<ReviewSyncApiError> result = sut.handleMethodValidationException(exception);

            // Then
            assertThat(result.getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST);

            assertThat(result.getBody())
                    .usingRecursiveComparison()
                    .isEqualTo(
                            new ReviewSyncApiError(
                                    ErrorCode.INVALID_REQUEST
                            )
                    );
        }

        @Test
        void shouldReturnInternalServerErrorWhenReturnValueIsInvalid() {
            // Given
            HandlerMethodValidationException exception = mock(HandlerMethodValidationException.class);

            when(exception.isForReturnValue()).thenReturn(true);

            // When
            ResponseEntity<ReviewSyncApiError> result = sut.handleMethodValidationException(exception);

            // Then
            assertThat(result.getStatusCode())
                    .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);

            assertThat(result.getBody())
                    .usingRecursiveComparison()
                    .isEqualTo(
                            new ReviewSyncApiError(
                                    ErrorCode.INTERNAL_ERROR
                            )
                    );
        }
    }

    @Nested
    class HandleUnexpectedException {

        @Test
        void shouldReturnInternalServerError() {
            // Given
            Exception exception = new IllegalStateException("Unexpected error");

            // When
            ResponseEntity<ReviewSyncApiError> result = sut.handleUnexpectedException(exception);

            // Then
            assertThat(result.getStatusCode())
                    .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);

            assertThat(result.getBody())
                    .usingRecursiveComparison()
                    .isEqualTo(
                            new ReviewSyncApiError(
                                    ErrorCode.INTERNAL_ERROR
                            )
                    );
        }
    }
}
