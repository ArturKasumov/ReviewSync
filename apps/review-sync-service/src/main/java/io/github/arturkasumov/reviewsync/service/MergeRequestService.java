package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.domain.ProjectEntity;
import io.github.arturkasumov.reviewsync.dto.MergeRequestCommentAuthor;
import io.github.arturkasumov.reviewsync.dto.OpenMergeRequestData;
import io.github.arturkasumov.reviewsync.dto.ProjectData;
import io.github.arturkasumov.reviewsync.dto.ReviewerData;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import io.github.arturkasumov.reviewsync.exception.MergeRequestNotFoundException;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestMapper;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import io.github.arturkasumov.reviewsync.repository.ProjectRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.arturkasumov.reviewsync.repository.specification.MergeRequestSpecifications.*;

@Service
public class MergeRequestService {

    private final MergeRequestRepository mergeRequestRepository;
    private final ProjectRepository projectRepository;
    private final GitLabUserService gitLabUserService;
    private final MergeRequestMapper mergeRequestMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final Set<Long> projectIds;

    public MergeRequestService(MergeRequestRepository mergeRequestRepository,
                               ProjectRepository projectRepository,
                               GitLabUserService gitLabUserService,
                               MergeRequestMapper mergeRequestMapper,
                               GitLabWebhookProperties properties,
                               ApplicationEventPublisher eventPublisher) {
        this.mergeRequestRepository = mergeRequestRepository;
        this.projectRepository = projectRepository;
        this.gitLabUserService = gitLabUserService;
        this.mergeRequestMapper = mergeRequestMapper;
        this.eventPublisher = eventPublisher;
        this.projectIds = Set.copyOf(properties.signingTokens().keySet());
    }

    @Transactional
    public void openMergeRequest(OpenMergeRequestData data) {
        if (mergeRequestRepository.existsById(data.id())) {
            return;
        }

        if (!projectRepository.existsById(data.project().id())) {
            createProject(data.project());
        }

        GitLabUserEntity author = gitLabUserService.findOrCreateUser(data.author());
        MergeRequestEntity request = mergeRequestMapper.toMergeRequestEntity(data, author);
        synchronizeReviewers(request, data.reviewers());
        mergeRequestRepository.save(request);
        eventPublisher.publishEvent(new MergeRequestStatusChangedEvent());
    }

    @Transactional
    public void closeMergeRequest(Long id) {
        MergeRequestEntity request = getMergeRequest(id);
        request.close();
        eventPublisher.publishEvent(new MergeRequestStatusChangedEvent());
    }

    @Transactional
    public void mergeMergeRequest(Long id) {
        MergeRequestEntity request = getMergeRequest(id);
        if (request.getStatus() == GitLabMergeRequestStatus.MERGE) {
            return;
        }

        request.merge();
        eventPublisher.publishEvent(new MergeRequestStatusChangedEvent());
    }

    @Transactional
    public void updateReviewers(Long projectId, Long id, List<ReviewerData> reviewers) {
        mergeRequestRepository.findById(id)
                .filter(request -> projectId.equals(request.getProjectId()))
                .ifPresent(request -> {
                    if (synchronizeReviewers(request, reviewers)) {
                        eventPublisher.publishEvent(new MergeRequestStatusChangedEvent());
                    }
                });
    }

    private boolean synchronizeReviewers(MergeRequestEntity request, List<ReviewerData> reviewers) {
        if (reviewers == null) {
            return false;
        }
        Map<GitLabUserEntity, ReviewerState> current = request.getReviewers();
        Map<GitLabUserEntity, ReviewerState> assigned = new HashMap<>();
        for (ReviewerData reviewer : reviewers) {
            GitLabUserEntity user = gitLabUserService.findOrCreateUser(reviewer.user());
            ReviewerState state = reviewer.state();
            assigned.put(user, state == null ? current.getOrDefault(user, ReviewerState.UNREVIEWED) : state);
        }
        if (current.equals(assigned)) {
            return false;
        }
        current.keySet().retainAll(assigned.keySet());
        current.putAll(assigned);
        return true;
    }

    public MergeRequestEntity getMergeRequest(Long id) {
        return mergeRequestRepository.findById(id)
                .orElseThrow(MergeRequestNotFoundException::new);
    }

    private void createProject(ProjectData project) {
        projectRepository.save(new ProjectEntity(project.id(), project.name(), project.url(), true));
    }

    @Transactional(readOnly = true)
    public MergeRequestPageResponse getMergeRequests(GitLabMergeRequestStatus status,
                                                     Long authorId,
                                                     Long reviewerId,
                                                     Pageable pageable) {
        Specification<MergeRequestEntity> specification = Specification
                .where(belongsToProjects(projectIds))
                .and(hasStatus(status))
                .and(authoredBy(authorId))
                .and(awaitingReviewBy(reviewerId))
                .and(fetchAuthorAndProject());

        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), MERGE_REQUEST_SORT);
        Slice<MergeRequestEntity> mergeRequests = mergeRequestRepository.findBy(
                specification, query -> query.slice(sortedPageable)
        );

        Set<MergeRequestCommentAuthor> commentAuthors = mergeRequests.isEmpty()
                ? Set.of()
                : mergeRequestRepository.findCommentAuthors(mergeRequests.stream().map(MergeRequestEntity::getId).toList());
        Slice<MergeRequestResponse> response = mergeRequests.map(
                request -> mergeRequestMapper.toMergeRequestResponse(request, commentAuthors)
        );
        return new MergeRequestPageResponse(response.getContent(), response.hasNext());
    }
}
