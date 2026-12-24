package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldNameConstants;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "gitlab_user")
@Getter
@FieldNameConstants
@NoArgsConstructor
@AllArgsConstructor
public class GitLabUserEntity implements Persistable<Long> {

    @Id
    private Long id;

    private String name;

    private String avatarUrl;

    @Transient
    private boolean isNew = true;

    public GitLabUserEntity(Long id, String name, String avatarUrl) {
        this(id, name, avatarUrl, true);
    }

    @PostLoad
    @PostPersist
    private void markPersisted() {
        isNew = false;
    }
}
