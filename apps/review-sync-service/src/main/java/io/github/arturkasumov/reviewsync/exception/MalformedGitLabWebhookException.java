package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class MalformedGitLabWebhookException extends ReviewSyncException {

    public MalformedGitLabWebhookException(Throwable cause) {
        super(ErrorCode.INVALID_REQUEST, cause);
    }
}
