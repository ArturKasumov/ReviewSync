package io.github.arturkasumov.reviewsync.dto.response;

public record GitLabUserResponse(
        Long id,
        String name,
        String avatarUrl
) {
}
