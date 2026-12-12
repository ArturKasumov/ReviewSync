package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabDeliveryHeaders;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.service.webhook.GitLabSignatureVerifier;
import io.github.arturkasumov.reviewsync.service.webhook.GitLabWebhookPayloadReader;
import io.github.arturkasumov.reviewsync.service.webhook.GitLabWebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1")
@RequiredArgsConstructor
public class GitLabWebhookController {

    private static final String WEBHOOK_ID_HEADER = "webhook-id";
    private static final String WEBHOOK_TIMESTAMP_HEADER = "webhook-timestamp";
    private static final String WEBHOOK_SIGNATURE_HEADER = "webhook-signature";

    private final GitLabSignatureVerifier signatureVerifier;
    private final GitLabWebhookPayloadReader payloadReader;
    private final GitLabWebhookService webhookService;

    @PostMapping(
            path = "/webhooks/gitlab"
    )
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void receive(@RequestHeader HttpHeaders headers,
                        @RequestBody byte[] body) {

        GitLabDeliveryHeaders deliveryHeaders = new GitLabDeliveryHeaders(
                headers.getFirst(WEBHOOK_ID_HEADER),
                headers.getFirst(WEBHOOK_TIMESTAMP_HEADER),
                headers.getFirst(WEBHOOK_SIGNATURE_HEADER)
        );

        GitLabWebhookPayload webhookPayload = payloadReader.readPayload(body, GitLabWebhookPayload.class);
        signatureVerifier.verify(webhookPayload.project(), deliveryHeaders, body);
        webhookService.applyWebhook(webhookPayload);
    }
}
