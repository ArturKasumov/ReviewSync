package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "merge_request_comment")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MergeRequestComment {

    @Id
    @Column(
            name = "note_id"
    )
    private Long noteId;

    @Embedded
    private MergeRequestId mergeRequestId;

    @Column(
            name = "discussion_id"
    )
    private String discussionId;

    @Column(
            name = "author_id",
            nullable = false
    )
    private long authorId;

    @Column(
            name = "author_name",
            nullable = false,
            columnDefinition = "text"
    )
    private String authorName;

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
}
