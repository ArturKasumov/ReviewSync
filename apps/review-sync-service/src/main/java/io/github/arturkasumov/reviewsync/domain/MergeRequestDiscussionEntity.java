package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "merge_request_discussion")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MergeRequestDiscussionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "merge_request_id",
            nullable = false
    )
    private MergeRequestEntity mergeRequest;

    private String gitlabDiscussionId;
}
