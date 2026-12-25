package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.config.SseProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.session.HttpSessionDestroyedEvent;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MergeRequestSseServiceTest {

    private static final Duration CONNECTION_TIMEOUT = Duration.ofMinutes(30);

    private static final Duration RECONNECT_DELAY = Duration.ofSeconds(2);

    @Mock
    private SseProperties properties;

    @InjectMocks
    private MergeRequestSseService sut;

    private MockedConstruction<SseEmitter> emitterConstruction;

    @BeforeEach
    void setUp() {
        when(properties.connectionTimeout())
                .thenReturn(CONNECTION_TIMEOUT);

        when(properties.reconnectDelay())
                .thenReturn(RECONNECT_DELAY);

        emitterConstruction = mockConstruction(SseEmitter.class);
    }

    @AfterEach
    void tearDown() {
        emitterConstruction.close();
    }

    @Nested
    class Subscribe {

        @Test
        void shouldSendReadyEventWhenClientSubscribes() throws IOException {
            // When
            SseEmitter connection = sut.subscribe("session-1");

            // Then
            assertThat(emitterConstruction.constructed())
                    .containsExactly(connection);

            ArgumentCaptor<SseEmitter.SseEventBuilder> eventCaptor = ArgumentCaptor
                    .forClass(SseEmitter.SseEventBuilder.class);

            verify(connection).send(eventCaptor.capture());

            assertThat(getEventContent(eventCaptor.getValue()))
                    .contains("event:ready\n")
                    .contains("retry:2000\n")
                    .contains("data:ready\n");
        }

        @Test
        void shouldRegisterConnectionCallbacks() throws IOException {
            // When
            SseEmitter connection = sut.subscribe("session-1");

            // Then
            verify(connection).onCompletion(any());
            verify(connection).onError(any());
            verify(connection).onTimeout(any());
        }

        @Test
        void shouldCloseConnectionWhenServiceIsStopping() throws IOException {
            // Given
            sut.closeConnections();

            // When
            SseEmitter connection = sut.subscribe("session-1");

            // Then
            verify(connection).complete();
        }

        @Test
        void shouldPropagateExceptionWhenReadyEventFails() {
            // Given
            Exception exception = new IOException("Failed to send ready event");

            emitterConstruction.close();

            emitterConstruction = mockConstruction(
                    SseEmitter.class,
                    (connection, context) -> doThrow(exception)
                            .when(connection)
                            .send(any(SseEmitter.SseEventBuilder.class))
            );

            // When / Then
            assertThatThrownBy(() -> sut.subscribe("session-1"))
                    .isSameAs(exception);
        }
    }

    @Nested
    class BroadcastChange {

        @Test
        void shouldBroadcastChangeToAllConnections() throws IOException {
            // Given
            SseEmitter firstConnection = sut.subscribe("session-1");
            SseEmitter secondConnection = sut.subscribe("session-1");
            SseEmitter thirdConnection = sut.subscribe("session-2");

            clearInvocations(firstConnection, secondConnection, thirdConnection);

            // When
            sut.broadcastChange();

            // Then
            verify(firstConnection)
                    .send(any(SseEmitter.SseEventBuilder.class));

            verify(secondConnection)
                    .send(any(SseEmitter.SseEventBuilder.class));

            verify(thirdConnection)
                    .send(any(SseEmitter.SseEventBuilder.class));
        }

        @Test
        void shouldSendMergeRequestStatusChangedEvent() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            clearInvocations(connection);

            ArgumentCaptor<SseEmitter.SseEventBuilder> eventCaptor = ArgumentCaptor
                    .forClass(SseEmitter.SseEventBuilder.class);

            // When
            sut.broadcastChange();

            // Then
            verify(connection).send(eventCaptor.capture());

            assertThat(getEventContent(eventCaptor.getValue()))
                    .contains("event:merge_request_status_changed\n")
                    .contains("data:changed\n");
        }

        @Test
        void shouldRemoveConnectionWhenSendingFailsWithException() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            clearInvocations(connection);

            doThrow(new IOException("Connection closed"))
                    .when(connection)
                    .send(any(SseEmitter.SseEventBuilder.class));

            // When
            sut.broadcastChange();
            sut.broadcastChange();

            // Then
            verify(connection, times(1))
                    .send(any(SseEmitter.SseEventBuilder.class));
        }

        @Test
        void shouldContinueBroadcastingWhenOneConnectionFails() throws IOException {
            // Given
            SseEmitter failedConnection = sut.subscribe("session-1");
            SseEmitter activeConnection = sut.subscribe("session-1");

            clearInvocations(failedConnection, activeConnection);

            doThrow(new IOException("Connection closed"))
                    .when(failedConnection)
                    .send(any(SseEmitter.SseEventBuilder.class));

            // When
            sut.broadcastChange();
            sut.broadcastChange();

            // Then
            verify(failedConnection, times(1))
                    .send(any(SseEmitter.SseEventBuilder.class));

            verify(activeConnection, times(2))
                    .send(any(SseEmitter.SseEventBuilder.class));
        }
    }

    @Nested
    class SendHeartbeat {

        @Test
        void shouldSendHeartbeatToAllConnections() throws IOException {
            // Given
            SseEmitter firstConnection = sut.subscribe("session-1");
            SseEmitter secondConnection = sut.subscribe("session-1");

            clearInvocations(firstConnection, secondConnection);

            ArgumentCaptor<SseEmitter.SseEventBuilder> eventCaptor = ArgumentCaptor
                    .forClass(SseEmitter.SseEventBuilder.class);

            // When
            sut.sendHeartbeat();

            // Then
            verify(firstConnection).send(eventCaptor.capture());

            assertThat(getEventContent(eventCaptor.getValue()))
                    .isEqualTo(":heartbeat\n\n");

            verify(secondConnection).send(eventCaptor.capture());

            assertThat(getEventContent(eventCaptor.getValue()))
                    .isEqualTo(":heartbeat\n\n");
        }

        @Test
        void shouldRemoveConnectionWhenHeartbeatFails() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            clearInvocations(connection);

            doThrow(new IOException("Connection closed"))
                    .when(connection)
                    .send(any(SseEmitter.SseEventBuilder.class));

            // When
            sut.sendHeartbeat();
            sut.sendHeartbeat();

            // Then
            verify(connection, times(1))
                    .send(any(SseEmitter.SseEventBuilder.class));
        }
    }

    @Nested
    class CloseConnections {

        @Test
        void shouldCompleteAllConnections() throws IOException {
            // Given
            SseEmitter firstConnection = sut.subscribe("session-1");
            SseEmitter secondConnection = sut.subscribe("session-2");

            // When
            sut.closeConnections();

            // Then
            verify(firstConnection).complete();
            verify(secondConnection).complete();
        }

        @Test
        void shouldRemoveAllConnectionsWhenServiceIsStopping() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            clearInvocations(connection);

            // When
            sut.closeConnections();
            sut.broadcastChange();
            sut.sendHeartbeat();

            // Then
            verify(connection).complete();

            verify(connection, never())
                    .send(any(SseEmitter.SseEventBuilder.class));
        }

        @Test
        void shouldNotCompleteConnectionTwice() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            // When
            sut.closeConnections();
            sut.closeConnections();

            // Then
            verify(connection, times(1)).complete();
        }
    }

    @Nested
    class SessionLifecycle {

        @Test
        void shouldCloseOnlyConnectionsOfDestroyedSession() throws IOException {
            // Given
            SseEmitter firstConnection = sut.subscribe("session-1");
            SseEmitter secondConnection = sut.subscribe("session-1");
            SseEmitter otherConnection = sut.subscribe("session-2");
            MockHttpSession session = new MockHttpSession(null, "session-1");
            clearInvocations(firstConnection, secondConnection, otherConnection);

            // When
            sut.onSessionDestroyed(new HttpSessionDestroyedEvent(session));
            sut.broadcastChange();

            // Then
            verify(firstConnection).complete();
            verify(secondConnection).complete();
            verify(otherConnection, never()).complete();

            verify(firstConnection, never()).send(any(SseEmitter.SseEventBuilder.class));
            verify(secondConnection, never()).send(any(SseEmitter.SseEventBuilder.class));
            verify(otherConnection).send(any(SseEmitter.SseEventBuilder.class));
        }
    }

    @Nested
    class ConnectionLifecycle {

        @Test
        void shouldRemoveConnectionWhenConnectionCompletes() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");
            SseEmitter otherConnection = sut.subscribe("session-1");

            ArgumentCaptor<Runnable> callbackCaptor = ArgumentCaptor.forClass(Runnable.class);

            verify(connection).onCompletion(callbackCaptor.capture());

            clearInvocations(connection, otherConnection);

            // When
            callbackCaptor.getValue().run();
            sut.broadcastChange();

            // Then
            verify(connection, never())
                    .send(any(SseEmitter.SseEventBuilder.class));
            verify(otherConnection).send(any(SseEmitter.SseEventBuilder.class));
        }

        @Test
        void shouldRemoveConnectionWhenConnectionFails() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            ArgumentCaptor<Consumer<Throwable>> callbackCaptor = ArgumentCaptor.captor();

            verify(connection).onError(callbackCaptor.capture());

            clearInvocations(connection);

            // When
            callbackCaptor.getValue()
                    .accept(new IOException("Connection failed"));

            sut.broadcastChange();

            // Then
            verify(connection, never())
                    .send(any(SseEmitter.SseEventBuilder.class));
        }

        @Test
        void shouldCloseConnectionWhenConnectionTimesOut() throws IOException {
            // Given
            SseEmitter connection = sut.subscribe("session-1");

            ArgumentCaptor<Runnable> callbackCaptor = ArgumentCaptor.forClass(Runnable.class);

            verify(connection).onTimeout(callbackCaptor.capture());

            clearInvocations(connection);

            // When
            callbackCaptor.getValue().run();
            sut.broadcastChange();

            // Then
            verify(connection).complete();

            verify(connection, never())
                    .send(any(SseEmitter.SseEventBuilder.class));
        }
    }

    private static String getEventContent(SseEmitter.SseEventBuilder event) {
        return event.build().stream()
                .map(data -> String.valueOf(data.getData()))
                .collect(Collectors.joining());
    }
}
