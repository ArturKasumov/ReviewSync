package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestCommentEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestDiscussionEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.repository.MergeRequestCommentRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestDiscussionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MergeRequestCommentService {

    private final MergeRequestCommentRepository mergeRequestCommentRepository;
    private final MergeRequestService mergeRequestService;
    private final MergeRequestDiscussionRepository mergeRequestDiscussionRepository;
    private final GitLabUserService gitLabUserService;
    private final ApplicationEventPublisher eventPublisher;
    private final MergeRequestCommentMapper mergeRequestCommentMapper;

    @Transactional
    public void createMergeRequestComment(CreateMergeRequestCommentData data) {
        if (mergeRequestCommentRepository.existsById(data.id())) {
            log.warn("Merge request comment already exists: {}", data.id());
            return;
        }

        MergeRequestEntity mergeRequest = mergeRequestService.getMergeRequest(data.mergeRequest().id());
        GitLabUserEntity author = gitLabUserService.getOrCreateUser(data.author());
        MergeRequestDiscussionEntity discussion = findOrCreateDiscussion(mergeRequest, data.discussionId());
        MergeRequestCommentEntity comment = mergeRequestCommentMapper.toMergeRequestComment(data, discussion, author);
        mergeRequestCommentRepository.save(comment);
        eventPublisher.publishEvent(new MergeRequestCommentsChangedEvent());
    }

    private MergeRequestDiscussionEntity findOrCreateDiscussion(MergeRequestEntity mergeRequest, String discussionId) {
        return mergeRequestDiscussionRepository.findByMergeRequestIdAndGitlabDiscussionId(mergeRequest.getId(), discussionId)
                .orElseGet(() -> createDiscussion(mergeRequest, discussionId));
    }

    private MergeRequestDiscussionEntity createDiscussion(MergeRequestEntity mergeRequest, String discussionId) {
        return mergeRequestDiscussionRepository.save(new MergeRequestDiscussionEntity(null, mergeRequest, discussionId));
    }

    @Transactional(readOnly = true)
    public List<MergeRequestCommentResponse> getMergeRequestComments(long projectId, long mergeRequestNumber) {
        return mergeRequestCommentRepository.getAllComments(projectId, mergeRequestNumber)
                .stream()
                .map(mergeRequestCommentMapper::toMergeRequestCommentResponse)
                .toList();
    }
}
