package io.github.arturkasumov.reviewsync.domain;

import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "merge_request")
public class MergeRequest {

    @EmbeddedId
    private MergeRequestId id;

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

    @Column(
            name = "author_name",
            columnDefinition = "text"
    )
    private String authorName;

    @Column(
            name = "author_avatar_url",
            columnDefinition = "text"
    )
    private String authorAvatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 16
    )
    private GitLabMergeRequestStatus status;
}
