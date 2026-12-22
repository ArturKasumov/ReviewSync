package io.github.arturkasumov.reviewsync.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "project")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectEntity implements Persistable<Long> {

    @Id
    private Long id;

    private String name;

    private String url;

    @Transient
    private boolean isNew = true;

    @PostLoad
    @PostPersist
    private void markPersisted() {
        isNew = false;
    }
}
