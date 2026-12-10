package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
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
class MergeRequestStatusChangedListenerTest {

    @Mock
    private MergeRequestSseService mergeRequestSseService;

    @Mock
    private MergeRequestStatusChangedEvent event;

    @InjectMocks
    private MergeRequestStatusChangedListener sut;

    @Nested
    class OnMergeRequestStatusChanged {

        @Test
        void shouldBroadcastChangeWhenEventIsReceived() {
            // When
            sut.onMergeRequestStatusChanged(event);

            // Then
            verify(mergeRequestSseService).broadcastChange();
        }

        @Test
        void shouldPropagateExceptionWhenBroadcastFails() {
            // Given
            Exception exception =
                    new IllegalStateException("Failed to broadcast change");

            doThrow(exception)
                    .when(mergeRequestSseService)
                    .broadcastChange();

            // When / Then
            assertThatThrownBy(() -> sut.onMergeRequestStatusChanged(event))
                    .isSameAs(exception);
        }
    }
}