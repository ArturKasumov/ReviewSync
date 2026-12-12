package io.github.arturkasumov.reviewsync.dto.gitlab;

public record GitLabDeliveryHeaders(
        String deliveryId,
        String timestamp,
        String signature
) {
}
