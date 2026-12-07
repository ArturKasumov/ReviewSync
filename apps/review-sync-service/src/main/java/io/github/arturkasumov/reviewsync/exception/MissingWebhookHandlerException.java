package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class MissingWebhookHandlerException extends ReviewSyncException {

    public MissingWebhookHandlerException() {
        super(ErrorCode.UNSUPPORTED_WEBHOOK_TYPE);
    }
}
