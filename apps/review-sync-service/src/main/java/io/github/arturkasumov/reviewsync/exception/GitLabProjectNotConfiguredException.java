package io.github.arturkasumov.reviewsync.exception;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;

public class GitLabProjectNotConfiguredException extends ReviewSyncException {

    public GitLabProjectNotConfiguredException() {
        super(ErrorCode.GITLAB_PROJECT_NOT_CONFIGURED);
    }
}
