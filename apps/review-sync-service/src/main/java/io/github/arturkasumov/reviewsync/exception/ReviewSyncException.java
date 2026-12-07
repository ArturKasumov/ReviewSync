package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public abstract class ReviewSyncException extends RuntimeException {

    private final ErrorCode errorCode;

    protected ReviewSyncException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    protected ReviewSyncException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.defaultMessage(), cause);
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
