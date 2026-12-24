package io.github.arturkasumov.reviewsync.controller.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;
import io.github.arturkasumov.reviewsync.exception.ReviewSyncException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(ReviewSyncException.class)
    public ResponseEntity<ReviewSyncApiError> handleReviewSyncException(ReviewSyncException exception) {
        ErrorCode code = exception.errorCode();

        return ResponseEntity.status(code.status())
                .body(new ReviewSyncApiError(code));
    }

    @ExceptionHandler(
        {
                MissingServletRequestParameterException.class,
                MethodArgumentTypeMismatchException.class,
                MethodArgumentNotValidException.class,
                ConstraintViolationException.class,
                HttpMessageNotReadableException.class
        }
    )
    public ResponseEntity<ReviewSyncApiError> handleInvalidRequest() {
        ErrorCode code = ErrorCode.INVALID_REQUEST;

        return ResponseEntity.status(code.status())
                .body(new ReviewSyncApiError(code));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ReviewSyncApiError> handleMethodValidationException(HandlerMethodValidationException exception) {
        if (exception.isForReturnValue()) {
            return handleUnexpectedException(exception);
        }

        return handleInvalidRequest();
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleDisconnectedClient(AsyncRequestNotUsableException exception) {
        log.debug("Client disconnected: {}", exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ReviewSyncApiError> handleUnexpectedException(Exception exception) {
        log.error("Failure during processing: ", exception);

        ErrorCode code = ErrorCode.INTERNAL_ERROR;

        return ResponseEntity.status(code.status())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ReviewSyncApiError(code));
    }
}
