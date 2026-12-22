package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GitLabUserRepository extends JpaRepository<GitLabUserEntity, Long> {
}
