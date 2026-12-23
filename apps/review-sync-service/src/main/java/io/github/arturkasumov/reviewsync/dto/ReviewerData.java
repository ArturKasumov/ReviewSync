package io.github.arturkasumov.reviewsync.dto;

import io.github.arturkasumov.reviewsync.enums.ReviewerState;

public record ReviewerData(
        UserData user,
        ReviewerState state
) {
}
