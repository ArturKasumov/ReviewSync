package io.github.arturkasumov.reviewsync.domain;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.experimental.FieldNameConstants;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.springframework.data.domain.Persistable;

import java.util.HashMap;
import java.util.Map;

@Getter
@FieldNameConstants
@Setter
@Entity
@Table(name = "merge_request")
public class MergeRequestEntity implements Persistable<Long> {

    @Id
    private Long id;

    @Column(
            name = "project_id",
            nullable = false
    )
    private Long projectId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "project_id",
            insertable = false,
            updatable = false
    )
    @Setter(lombok.AccessLevel.NONE)
    private ProjectEntity project;

    @Column(nullable = false)
    private Long mergeRequestNumber;

    @Column(
            nullable = false,
            columnDefinition = "text"
    )
    private String title;

    @Column(
            nullable = false,
            columnDefinition = "text"
    )
    private String url;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "author_id",
            nullable = false
    )
    private GitLabUserEntity author;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 16
    )
    private GitLabMergeRequestStatus status;

    @ElementCollection
    @CollectionTable(
            name = "merge_request_reviewer",
            joinColumns = @JoinColumn(name = "merge_request_id")
    )
    @MapKeyJoinColumn(name = "user_id")
    @Enumerated(EnumType.STRING)
    @Column(
            name = "state",
            nullable = false,
            length = 32
    )
    @BatchSize(size = 50)
    @Setter(lombok.AccessLevel.NONE)
    private Map<GitLabUserEntity, ReviewerState> reviewers = new HashMap<>();

    @Transient
    @Setter(lombok.AccessLevel.NONE)
    private boolean isNew = true;

    public void close() {
        if (status != GitLabMergeRequestStatus.OPEN) {
            throw new IllegalStateException("Cannot close merge request with status " + status + ". Expected OPEN.");
        }

        status = GitLabMergeRequestStatus.CLOSE;
    }

    public void merge() {
        if (status != GitLabMergeRequestStatus.OPEN) {
            throw new IllegalStateException("Cannot merge request with status " + status + ". Expected OPEN.");
        }

        status = GitLabMergeRequestStatus.MERGE;
    }

    @PostLoad
    @PostPersist
    private void markPersisted() {
        isNew = false;
    }
}
