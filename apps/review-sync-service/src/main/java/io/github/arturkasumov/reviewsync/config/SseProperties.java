package io.github.arturkasumov.reviewsync.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("review-sync.sse")
public record SseProperties(
        Duration connectionTimeout,
        Duration reconnectDelay
) {
}
