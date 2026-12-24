package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.service.webhook.handler.GitLabWebhookHandler;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GitLabWebhookHandlerRegistryTest {

    private static final String UNKNOWN = "unknown";

    @Nested
    class Constructor {

        @Test
        void shouldRegisterMultipleHandlers() {
            // Given
            GitLabWebhookHandler mergeRequestHandler = createHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
            GitLabWebhookHandler commentHandler = createHandler(GitLabWebhookObjectKind.NOTE.getValue());

            // When
            GitLabWebhookHandlerRegistry sut = new GitLabWebhookHandlerRegistry(
                    List.of(mergeRequestHandler, commentHandler)
            );

            // Then
            assertThat(sut.getHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue()))
                    .containsSame(mergeRequestHandler);

            assertThat(sut.getHandler(GitLabWebhookObjectKind.NOTE.getValue()))
                    .containsSame(commentHandler);
        }

        @Test
        void shouldRejectDuplicateObjectKinds() {
            // Given
            GitLabWebhookHandler firstHandler = createHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
            GitLabWebhookHandler secondHandler = createHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
            List<GitLabWebhookHandler> handlers = List.of(firstHandler, secondHandler);

            // When / Then
            assertThatThrownBy(() -> new GitLabWebhookHandlerRegistry(handlers))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        void shouldRejectHandlerWithNullObjectKind() {
            // Given
            GitLabWebhookHandler handler = createHandler(null);
            List<GitLabWebhookHandler> handlers = List.of(handler);

            // When / Then
            assertThatThrownBy(() -> new GitLabWebhookHandlerRegistry(handlers))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class GetHandler {

        @Test
        void shouldReturnHandlerWhenObjectKindIsRegistered() {
            // Given
            GitLabWebhookHandler handler = createHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
            GitLabWebhookHandlerRegistry sut = new GitLabWebhookHandlerRegistry(List.of(handler));

            // When
            Optional<GitLabWebhookHandler> result = sut.getHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());

            // Then
            assertThat(result).containsSame(handler);
        }

        @Test
        void shouldReturnEmptyWhenObjectKindIsNotRegistered() {
            // Given
            GitLabWebhookHandler handler = createHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
            GitLabWebhookHandlerRegistry sut = new GitLabWebhookHandlerRegistry(List.of(handler));

            // When
            Optional<GitLabWebhookHandler> result = sut.getHandler(UNKNOWN);

            // Then
            assertThat(result).isEmpty();
        }

        @Test
        void shouldReturnEmptyWhenNoHandlersAreRegistered() {
            // Given
            GitLabWebhookHandlerRegistry sut = new GitLabWebhookHandlerRegistry(List.of());

            // When
            Optional<GitLabWebhookHandler> result = sut.getHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());

            // Then
            assertThat(result).isEmpty();
        }

        @Test
        void shouldRejectNullObjectKind() {
            // Given
            GitLabWebhookHandler handler = createHandler(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
            GitLabWebhookHandlerRegistry sut = new GitLabWebhookHandlerRegistry(List.of(handler));

            // When / Then
            assertThatThrownBy(() -> sut.getHandler(null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    private static GitLabWebhookHandler createHandler(String objectKind) {
        GitLabWebhookHandler handler = mock(GitLabWebhookHandler.class);
        when(handler.objectKind()).thenReturn(objectKind);
        return handler;
    }
}
