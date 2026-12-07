package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class GitLabSignatureCalculationException extends ReviewSyncException {

    public GitLabSignatureCalculationException(Throwable cause) {
        super(ErrorCode.INTERNAL_ERROR, cause);
    }
}
