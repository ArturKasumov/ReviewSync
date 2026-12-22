package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.ProjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<ProjectEntity, Long> {
}
