package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@EqualsAndHashCode
public class MergeRequestId implements Serializable {

    @Column(
            name = "project_id",
            nullable = false
    )
    private long projectId;

    @Column(
            name = "merge_request_id",
            nullable = false
    )
    private long mergeRequestId;
}
