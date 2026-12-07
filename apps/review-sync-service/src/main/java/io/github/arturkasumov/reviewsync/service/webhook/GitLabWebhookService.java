package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.exception.MissingWebhookHandlerException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GitLabWebhookService {

    private final GitLabWebhookHandlerRegistry webhookHandlerRegistry;

    public void applyWebhook(GitLabWebhookPayload payload) {
        String objectKind = payload.objectKind();
        if (objectKind == null || objectKind.isBlank()) {
            throw new InvalidGitLabWebhookException();
        }

        GitLabWebhookHandler webhookHandler = webhookHandlerRegistry.getHandler(objectKind)
                .orElseThrow(MissingWebhookHandlerException::new);

        webhookHandler.handle(payload);
    }
}
