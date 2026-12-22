package io.github.arturkasumov.reviewsync.enums;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INTERNAL_ERROR("REVIEW_SYNC_001",
            "An unexpected error occurred.",
            HttpStatus.INTERNAL_SERVER_ERROR),

    INVALID_REQUEST("REVIEW_SYNC_002",
            "The request is invalid.",
            HttpStatus.BAD_REQUEST),

    INVALID_GITLAB_SIGNATURE("REVIEW_SYNC_003",
            "GitLab webhook authentication failed.",
            HttpStatus.UNAUTHORIZED),

    GITLAB_PROJECT_NOT_CONFIGURED("REVIEW_SYNC_004",
            "The GitLab project is not configured.",
            HttpStatus.FORBIDDEN),

    UNSUPPORTED_WEBHOOK_TYPE("REVIEW_SYNC_005",
            "The webhook type is not supported.",
            HttpStatus.BAD_REQUEST),

    NOT_FOUND("REVIEW_SYNC_006",
            "Entity not found.",
            HttpStatus.NOT_FOUND);

    private final String code;
    private final String defaultMessage;
    private final HttpStatus status;

    ErrorCode(String code, String defaultMessage, HttpStatus status) {
        this.code = code;
        this.defaultMessage = defaultMessage;
        this.status = status;
    }

    public String code() {
        return code;
    }

    public String defaultMessage() {
        return defaultMessage;
    }

    public HttpStatus status() {
        return status;
    }

    public String reason() {
        return name();
    }
}
