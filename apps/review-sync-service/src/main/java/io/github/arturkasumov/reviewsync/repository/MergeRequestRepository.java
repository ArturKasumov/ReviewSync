package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.Set;

public interface MergeRequestRepository extends JpaRepository<MergeRequestEntity, Long> {

    @Query(
            value = """
                    SELECT request FROM MergeRequestEntity request JOIN FETCH request.author
                    WHERE request.projectId IN :projectIds AND request.status = :status
                    ORDER BY request.mergeRequestNumber DESC, request.projectId ASC
                    """
    )
    Slice<MergeRequestEntity> findByProjectsAndStatus(Set<Long> projectIds,
                                                      GitLabMergeRequestStatus status,
                                                      Pageable pageable);
}
