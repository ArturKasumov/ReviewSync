package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class InvalidGitLabWebhookException extends ReviewSyncException {

    public InvalidGitLabWebhookException() {
        super(ErrorCode.INVALID_REQUEST);
    }
}
