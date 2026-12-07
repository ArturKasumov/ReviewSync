package io.github.arturkasumov.reviewsync.dto.gitlab;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

public record GitLabMergeRequestAttributes(
        GitLabMergeRequestStatus action,
        @JsonProperty("iid") Long mergeRequestId,
        String title,
        String url) {
}
