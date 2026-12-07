package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;

public interface GitLabWebhookHandler {

    String objectKind();

    void handle(GitLabWebhookPayload payload);
}
