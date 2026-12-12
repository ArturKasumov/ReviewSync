package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.domain.MergeRequest;
import io.github.arturkasumov.reviewsync.dto.MergeRequestStatusChange;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class MergeRequestService {

    private final MergeRequestRepository repository;
    private final ApplicationEventPublisher eventPublisher;
    private final Set<Long> projectIds;

    public MergeRequestService(
            MergeRequestRepository repository,
            GitLabWebhookProperties properties,
            ApplicationEventPublisher eventPublisher) {

        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.projectIds = Set.copyOf(properties.signingTokens().keySet());
    }

    @Transactional
    public void applyStatusChange(MergeRequestStatusChange change) {
        int changedRows = switch (change.status()) {
            case OPEN -> repository.insertOpened(
                    change.projectId(),
                    change.mergeRequestId(),
                    change.title(),
                    change.url(),
                    change.authorName(),
                    change.authorAvatarUrl()
            );
            case CLOSE -> repository.closeOpened(
                    change.projectId(),
                    change.mergeRequestId(),
                    change.title(),
                    change.url()
            );
            default -> throw new IllegalArgumentException("Unsupported merge request action " + change.status());
        };

        if (changedRows > 0) {
            eventPublisher.publishEvent(new MergeRequestStatusChangedEvent());
        }
    }

    @Transactional(readOnly = true)
    public MergeRequestPageResponse getMergeRequests(GitLabMergeRequestStatus status, PageRequest pageRequest) {
        Slice<MergeRequest> mergeRequests = repository.findByProjectsAndStatus(
                projectIds,
                status,
                pageRequest
        );

        Slice<MergeRequestResponse> response = mergeRequests.map(
                mergeRequest -> new MergeRequestResponse(
                        mergeRequest.getId().getProjectId(),
                        mergeRequest.getId().getMergeRequestId(),
                        mergeRequest.getTitle(),
                        mergeRequest.getUrl(),
                        mergeRequest.getAuthorName(),
                        mergeRequest.getAuthorAvatarUrl(),
                        mergeRequest.getStatus()
                )
        );
        return new MergeRequestPageResponse(response.getContent(), response.hasNext());
    }
}
