package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.config.SseProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MergeRequestSseService {

    private static final String READY_EVENT = "ready";
    private static final String MERGE_REQUEST_STATUS_CHANGED_EVENT = "merge_request_status_changed";
    private static final String MERGE_REQUEST_COMMENTS_CHANGED_EVENT = "merge_request_comments_changed";

    private final SseProperties properties;
    private final Set<SseEmitter> connections = ConcurrentHashMap.newKeySet();
    private volatile boolean stopping;

    public SseEmitter subscribe() throws IOException {
        SseEmitter connection = createConnection();

        connection.send(
                SseEmitter.event().name(READY_EVENT)
                        .reconnectTime(properties.reconnectDelay().toMillis()).data(READY_EVENT)
        );

        connections.add(connection);
        if (stopping) {
            closeConnection(connection);
        }
        return connection;
    }

    @Scheduled(
            fixedDelay = 15,
            timeUnit = TimeUnit.SECONDS
    )
    public void sendHeartbeat() {
        connections.forEach(connection -> send(connection, SseEmitter.event().comment("heartbeat")));
    }

    @EventListener(ContextClosedEvent.class)
    public void closeConnections() {
        stopping = true;
        connections.forEach(this::closeConnection);
    }

    public void broadcastChange() {
        connections.forEach(
                connection -> send(
                        connection, SseEmitter.event()
                                .name(MERGE_REQUEST_STATUS_CHANGED_EVENT).data("changed")
                )
        );
    }

    public void broadcastCommentsChange() {
        connections.forEach(
                connection -> send(
                        connection,
                        SseEmitter.event().name(MERGE_REQUEST_COMMENTS_CHANGED_EVENT).data("changed")
                )
        );
    }

    private SseEmitter createConnection() {
        SseEmitter connection = new SseEmitter(properties.connectionTimeout().toMillis());
        connection.onCompletion(() -> connections.remove(connection));
        connection.onError(error -> connections.remove(connection));
        connection.onTimeout(() -> closeConnection(connection));
        return connection;
    }

    private void send(SseEmitter connection, SseEmitter.SseEventBuilder event) {
        try {
            connection.send(event);
        } catch (IOException | IllegalStateException exception) {
            connections.remove(connection);
            log.debug("Removed disconnected SSE client", exception);
        }
    }

    private void closeConnection(SseEmitter connection) {
        connections.remove(connection);
        connection.complete();
    }
}
