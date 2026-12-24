package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequestCommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MergeRequestCommentRepository extends JpaRepository<MergeRequestCommentEntity, Long> {

    @Query("""
           SELECT c FROM MergeRequestCommentEntity c
           JOIN FETCH c.author
           JOIN FETCH c.discussion d
           WHERE d.mergeRequest.projectId = :projectId AND d.mergeRequest.mergeRequestNumber = :mergeRequestNumber
           ORDER BY c.createdAt, c.id
           """)
    List<MergeRequestCommentEntity> getAllComments(long projectId, long mergeRequestNumber);
}
