package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.exception.MissingWebhookHandlerException;
import io.github.arturkasumov.reviewsync.service.webhook.handler.GitLabWebhookHandler;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
public class GitLabWebhookService {

    private final GitLabWebhookHandlerRegistry webhookHandlerRegistry;

    public void applyWebhook(@Valid GitLabWebhookPayload payload) {
        GitLabWebhookHandler webhookHandler = webhookHandlerRegistry.getHandler(payload.objectKind())
                .orElseThrow(MissingWebhookHandlerException::new);

        webhookHandler.handle(payload);
    }
}
