package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class MergeRequestNotFoundException extends ReviewSyncException {

    public MergeRequestNotFoundException() {
        super(ErrorCode.NOT_FOUND);
    }
}
