package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class InvalidGitLabSignatureException extends ReviewSyncException {

    public InvalidGitLabSignatureException() {
        super(ErrorCode.INVALID_GITLAB_SIGNATURE);
    }
}
