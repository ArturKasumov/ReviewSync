package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

@Entity
@Table(name = "merge_request_comment")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MergeRequestCommentEntity implements Persistable<Long> {

    @Id
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "discussion_id",
            nullable = false
    )
    private MergeRequestDiscussionEntity discussion;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "author_id",
            nullable = false
    )
    private GitLabUserEntity author;

    @Column(
            name = "body",
            nullable = false,
            columnDefinition = "text"
    )
    private String body;

    @Column(
            name = "created_at",
            nullable = false
    )
    private Instant createdAt;

    @Column(
            name = "file_path",
            columnDefinition = "text"
    )
    private String filePath;

    @Column(
            name = "old_line"
    )
    private Integer oldLine;

    @Column(
            name = "new_line"
    )
    private Integer newLine;

    @Column(
            name = "diff",
            columnDefinition = "text"
    )
    private String diff;

    @Transient
    private boolean isNew = true;

    @PostLoad
    @PostPersist
    private void markPersisted() {
        isNew = false;
    }

    public MergeRequestEntity getMergeRequest() {
        return discussion.getMergeRequest();
    }

    public String getDiscussionId() {
        return discussion.getGitlabDiscussionId();
    }

    public Long getAuthorId() {
        return author.getId();
    }

    public String getAuthorName() {
        return author.getName();
    }
}
