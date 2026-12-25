package io.github.arturkasumov.reviewsync.dto.response;

public record CurrentUserResponse(
        long id,
        String name,
        String username,
        String avatarUrl,
        String csrfToken,
        String csrfHeaderName
) {
}
