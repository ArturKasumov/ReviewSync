package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.dto.MergeRequestCommentAuthor;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Set;

public interface MergeRequestRepository extends JpaRepository<MergeRequestEntity, Long> {

    @Query("""
           SELECT DISTINCT new io.github.arturkasumov.reviewsync.dto.MergeRequestCommentAuthor(
               c.discussion.mergeRequest.id, c.author.id
           )
           FROM MergeRequestCommentEntity c
           WHERE c.discussion.mergeRequest.id IN :mergeRequestIds
           """)
    Set<MergeRequestCommentAuthor> findCommentAuthors(java.util.List<Long> mergeRequestIds);

    @Query(
            value = """
                    SELECT request FROM MergeRequestEntity request JOIN FETCH request.author
                    JOIN FETCH request.project
                    WHERE request.projectId IN :projectIds AND request.status = :status
                    ORDER BY request.mergeRequestNumber DESC, request.projectId ASC
                    """
    )
    Slice<MergeRequestEntity> findByProjectsAndStatus(Set<Long> projectIds,
                                                      GitLabMergeRequestStatus status,
                                                      Pageable pageable);
}
