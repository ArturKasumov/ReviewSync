package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.dto.MergeRequestCommentAuthor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Set;

public interface MergeRequestRepository
        extends
            JpaRepository<MergeRequestEntity, Long>,
            JpaSpecificationExecutor<MergeRequestEntity> {

    @Query("""
           SELECT DISTINCT new io.github.arturkasumov.reviewsync.dto.MergeRequestCommentAuthor(
               c.discussion.mergeRequest.id, c.author.id
           )
           FROM MergeRequestCommentEntity c
           WHERE c.discussion.mergeRequest.id IN :mergeRequestIds
           """)
    Set<MergeRequestCommentAuthor> findCommentAuthors(List<Long> mergeRequestIds);
}
