package io.github.arturkasumov.reviewsync.dto.response;

import java.util.List;

public record MergeRequestPageResponse(
        List<MergeRequestResponse> mergeRequests,
        boolean hasNextPage
) {
}
