package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MergeRequestCommentsChangedListenerTest {

    @Mock
    private MergeRequestSseService mergeRequestSseService;

    @InjectMocks
    private MergeRequestCommentsChangedListener sut;

    @Nested
    class OnCommentsChanged {

        @Test
        void shouldBroadcastCommentsChangeWhenEventIsReceived() {
            // Given
            MergeRequestCommentsChangedEvent event = new MergeRequestCommentsChangedEvent();

            // When
            sut.onCommentsChanged(event);

            // Then
            verify(mergeRequestSseService).broadcastCommentsChange();
        }

        @Test
        void shouldPropagateExceptionWhenBroadcastFails() {
            // Given
            MergeRequestCommentsChangedEvent event = new MergeRequestCommentsChangedEvent();
            Exception exception = new IllegalStateException("Failed to broadcast comments change");

            doThrow(exception)
                    .when(mergeRequestSseService)
                    .broadcastCommentsChange();

            // When / Then
            assertThatThrownBy(() -> sut.onCommentsChanged(event))
                    .isSameAs(exception);
        }
    }
}
