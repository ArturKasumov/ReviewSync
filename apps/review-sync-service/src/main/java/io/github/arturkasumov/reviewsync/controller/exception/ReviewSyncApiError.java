package io.github.arturkasumov.reviewsync.controller.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.arturkasumov.reviewsync.enums.ErrorCode;

import java.util.List;

public record ReviewSyncApiError(
        String code,
        String reason,
        String message,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<FieldDetail> details
) {

    ReviewSyncApiError(ErrorCode errorCode) {
        this(errorCode, null);
    }

    ReviewSyncApiError(ErrorCode errorCode, List<FieldDetail> details) {
        this(errorCode.code(), errorCode.reason(), errorCode.defaultMessage(), details);
    }

    record FieldDetail(
            String field,
            String message
    ) {
    }
}
