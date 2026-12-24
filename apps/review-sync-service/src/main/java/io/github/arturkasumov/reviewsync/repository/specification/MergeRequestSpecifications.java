package io.github.arturkasumov.reviewsync.repository.specification;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import jakarta.persistence.criteria.MapJoin;
import lombok.experimental.UtilityClass;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.Set;

@UtilityClass
public final class MergeRequestSpecifications {

    public static final Sort MERGE_REQUEST_SORT = Sort.by(
            Sort.Order.desc(MergeRequestEntity.Fields.mergeRequestNumber),
            Sort.Order.asc(MergeRequestEntity.Fields.projectId)
    );

    private static final Set<ReviewerState> PENDING_REVIEW_STATES = Set.of(
            ReviewerState.UNREVIEWED,
            ReviewerState.REVIEW_STARTED,
            ReviewerState.UNAPPROVED,
            ReviewerState.REVIEW_FAILED,
            ReviewerState.UNKNOWN
    );

    public static Specification<MergeRequestEntity> belongsToProjects(Set<Long> projectIds) {
        return (root, query, criteriaBuilder) ->
                root.get(MergeRequestEntity.Fields.projectId).in(projectIds);
    }

    public static Specification<MergeRequestEntity> hasStatus(GitLabMergeRequestStatus status) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get(MergeRequestEntity.Fields.status), status);
    }

    public static Specification<MergeRequestEntity> authoredBy(Long authorId) {
        if (authorId == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get(MergeRequestEntity.Fields.author).get(GitLabUserEntity.Fields.id), authorId);
    }

    public static Specification<MergeRequestEntity> awaitingReviewBy(Long reviewerId) {
        if (reviewerId == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> {
            MapJoin<MergeRequestEntity, GitLabUserEntity, ReviewerState> reviewer = root
                    .joinMap(MergeRequestEntity.Fields.reviewers);
            return criteriaBuilder.and(
                    criteriaBuilder.equal(root.get(MergeRequestEntity.Fields.status), GitLabMergeRequestStatus.OPEN),
                    criteriaBuilder.equal(reviewer.key().get(GitLabUserEntity.Fields.id), reviewerId),
                    reviewer.value().in(PENDING_REVIEW_STATES)
            );
        };
    }

    public static Specification<MergeRequestEntity> fetchAuthorAndProject() {
        return (root, query, criteriaBuilder) -> {
            root.fetch(MergeRequestEntity.Fields.author);
            root.fetch(MergeRequestEntity.Fields.project);
            return null;
        };
    }
}
