package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "merge_request_comment")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MergeRequestComment {

    @Id
    private Long noteId;

    @Embedded
    private MergeRequestId mergeRequestId;

    @Column
    private String discussionId;

    @Column(nullable = false)
    private long authorId;

    @Column(
            nullable = false,
            columnDefinition = "text"
    )
    private String authorName;

    @Column(
            nullable = false,
            columnDefinition = "text"
    )
    private String body;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(columnDefinition = "text")
    private String filePath;

    private Integer oldLine;

    private Integer newLine;

    @Column(columnDefinition = "text")
    private String diff;
}
