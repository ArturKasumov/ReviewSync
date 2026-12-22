package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequestDiscussionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MergeRequestDiscussionRepository extends JpaRepository<MergeRequestDiscussionEntity, Long> {

    Optional<MergeRequestDiscussionEntity> findByMergeRequestIdAndGitlabDiscussionId(
                                                                                     Long mergeRequestId,
                                                                                     String gitlabDiscussionId);
}
