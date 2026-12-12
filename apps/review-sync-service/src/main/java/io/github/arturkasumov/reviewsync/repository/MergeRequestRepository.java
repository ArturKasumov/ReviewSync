package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequest;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Set;

public interface MergeRequestRepository extends JpaRepository<MergeRequest, MergeRequestId> {

    @Query(
            value = """
                    SELECT request FROM MergeRequest request
                    WHERE request.id.projectId IN :projectIds AND request.status = :status
                    ORDER BY request.id.mergeRequestId DESC, request.id.projectId ASC
                    """
    )
    Slice<MergeRequest> findByProjectsAndStatus(Set<Long> projectIds,
                                                GitLabMergeRequestStatus status,
                                                Pageable pageable);

    @Modifying
    @Query(
            value = """
                    INSERT INTO merge_request (project_id, merge_request_id, title, url, author_name, author_avatar_url, status)
                    VALUES (:projectId, :mergeRequestId, :title, :url, :authorName, :authorAvatarUrl, 'OPEN')
                    ON CONFLICT (project_id, merge_request_id) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertOpened(long projectId,
                     long mergeRequestId,
                     String title,
                     String url,
                     String authorName,
                     String authorAvatarUrl);

    @Modifying
    @Query(
            value = """
                    UPDATE merge_request
                    SET title = :title, url = :url, status = 'CLOSE'
                    WHERE project_id = :projectId AND merge_request_id = :mergeRequestId AND status = 'OPEN'
                    """,
            nativeQuery = true
    )
    int closeOpened(long projectId,
                    long mergeRequestId,
                    String title,
                    String url);
}
