package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.config.SseProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.web.session.HttpSessionDestroyedEvent;
import org.springframework.security.web.session.HttpSessionIdChangedEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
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
    private final Map<String, Set<SseEmitter>> connections = new ConcurrentHashMap<>();
    private volatile boolean stopping;

    public SseEmitter subscribe(String sessionId) throws IOException {
        SseEmitter connection = createConnection(sessionId);

        connection.send(
                SseEmitter.event().name(READY_EVENT)
                        .reconnectTime(properties.reconnectDelay().toMillis()).data(READY_EVENT)
        );

        connections.compute(sessionId, (id, sessionConnections) -> {
            Set<SseEmitter> activeConnections = sessionConnections == null
                    ? ConcurrentHashMap.newKeySet()
                    : sessionConnections;
            activeConnections.add(connection);
            return activeConnections;
        });
        if (stopping) {
            closeConnection(sessionId, connection);
        }
        return connection;
    }

    @Scheduled(
            fixedDelay = 15,
            timeUnit = TimeUnit.SECONDS
    )
    public void sendHeartbeat() {
        connections.forEach(
                (sessionId, sessionConnections) -> sessionConnections.forEach(
                        connection -> send(sessionId, connection, SseEmitter.event().comment("heartbeat"))
                )
        );
    }

    @EventListener(ContextClosedEvent.class)
    public void closeConnections() {
        stopping = true;
        connections.keySet().forEach(this::closeSessionConnections);
    }

    @EventListener
    public void onSessionDestroyed(HttpSessionDestroyedEvent event) {
        closeSessionConnections(event.getId());
    }

    @EventListener
    public void onSessionIdChanged(HttpSessionIdChangedEvent event) {
        closeSessionConnections(event.getOldSessionId());
    }

    private void closeSessionConnections(String sessionId) {
        Set<SseEmitter> sessionConnections = connections.remove(sessionId);
        if (sessionConnections != null) {
            sessionConnections.forEach(SseEmitter::complete);
        }
    }

    public void broadcastChange() {
        connections.forEach(
                (sessionId, sessionConnections) -> sessionConnections.forEach(
                        connection -> send(
                                sessionId, connection, SseEmitter.event()
                                        .name(MERGE_REQUEST_STATUS_CHANGED_EVENT).data("changed")
                        )
                )
        );
    }

    public void broadcastCommentsChange() {
        connections.forEach(
                (sessionId, sessionConnections) -> sessionConnections.forEach(
                        connection -> send(
                                sessionId, connection,
                                SseEmitter.event().name(MERGE_REQUEST_COMMENTS_CHANGED_EVENT).data("changed")
                        )
                )
        );
    }

    private SseEmitter createConnection(String sessionId) {
        SseEmitter connection = new SseEmitter(properties.connectionTimeout().toMillis());
        connection.onCompletion(() -> removeConnection(sessionId, connection));
        connection.onError(error -> removeConnection(sessionId, connection));
        connection.onTimeout(() -> closeConnection(sessionId, connection));
        return connection;
    }

    private void send(String sessionId, SseEmitter connection, SseEmitter.SseEventBuilder event) {
        try {
            connection.send(event);
        } catch (IOException | IllegalStateException exception) {
            removeConnection(sessionId, connection);
            log.debug("Removed disconnected SSE client", exception);
        }
    }

    private void closeConnection(String sessionId, SseEmitter connection) {
        removeConnection(sessionId, connection);
        connection.complete();
    }

    private void removeConnection(String sessionId, SseEmitter connection) {
        connections.computeIfPresent(sessionId, (id, sessionConnections) -> {
            sessionConnections.remove(connection);
            return sessionConnections.isEmpty() ? null : sessionConnections;
        });
    }
}
