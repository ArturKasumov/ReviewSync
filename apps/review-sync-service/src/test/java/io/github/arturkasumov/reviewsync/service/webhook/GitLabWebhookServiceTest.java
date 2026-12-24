package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.exception.MissingWebhookHandlerException;
import io.github.arturkasumov.reviewsync.service.webhook.handler.GitLabWebhookHandler;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GitLabWebhookServiceTest {

    private static final String MERGE_REQUEST = GitLabWebhookObjectKind.MERGE_REQUEST.getValue();

    @Mock
    private GitLabWebhookHandlerRegistry webhookHandlerRegistry;

    @Mock
    private GitLabWebhookHandler webhookHandler;

    @Mock
    private GitLabWebhookPayload payload;

    @InjectMocks
    private GitLabWebhookService sut;

    @Nested
    class ApplyWebhook {

        @Test
        void shouldDelegateWebhookToRegisteredHandler() {
            // Given
            when(payload.objectKind()).thenReturn(MERGE_REQUEST);

            when(webhookHandlerRegistry.getHandler(MERGE_REQUEST))
                    .thenReturn(Optional.of(webhookHandler));

            // When
            sut.applyWebhook(payload);

            // Then
            verify(webhookHandlerRegistry).getHandler(MERGE_REQUEST);
            verify(webhookHandler).handle(payload);
        }

        @Test
        void shouldRejectWebhookWhenHandlerIsMissing() {
            // Given
            when(payload.objectKind()).thenReturn(MERGE_REQUEST);

            when(webhookHandlerRegistry.getHandler(MERGE_REQUEST))
                    .thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> sut.applyWebhook(payload))
                    .isInstanceOf(MissingWebhookHandlerException.class);

            verifyNoInteractions(webhookHandler);
        }

        @Test
        void shouldPropagateExceptionWhenHandlerFails() {
            // Given
            Exception exception = new IllegalStateException("Webhook processing failed");

            when(payload.objectKind()).thenReturn(MERGE_REQUEST);

            when(webhookHandlerRegistry.getHandler(MERGE_REQUEST))
                    .thenReturn(Optional.of(webhookHandler));

            doThrow(exception).when(webhookHandler).handle(payload);

            // When / Then
            assertThatThrownBy(() -> sut.applyWebhook(payload))
                    .isSameAs(exception);

            verify(webhookHandler).handle(payload);
        }

        @Test
        void shouldPropagateExceptionWhenRegistryFails() {
            // Given
            Exception exception = new IllegalStateException("Handler lookup failed");

            when(payload.objectKind()).thenReturn(MERGE_REQUEST);

            when(webhookHandlerRegistry.getHandler(MERGE_REQUEST))
                    .thenThrow(exception);

            // When / Then
            assertThatThrownBy(() -> sut.applyWebhook(payload))
                    .isSameAs(exception);

            verifyNoInteractions(webhookHandler);
        }
    }
}
