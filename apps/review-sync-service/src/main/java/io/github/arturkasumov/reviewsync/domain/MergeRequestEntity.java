package io.github.arturkasumov.reviewsync.domain;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Persistable;

@Getter
@Setter
@Entity
@Table(name = "merge_request")
public class MergeRequestEntity implements Persistable<Long> {

    @Id
    private Long id;

    @Column(nullable = false)
    private Long projectId;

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
