package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.repository.MergeRequestCommentRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MergeRequestCommentService {

    private final MergeRequestCommentRepository mergeRequestCommentRepository;
    private final MergeRequestRepository mergeRequestRepository;
    private final ApplicationEventPublisher events;

    @Transactional
    public void createComment(MergeRequestComment comment) {
        MergeRequestId id = comment.getMergeRequestId();
        if (!mergeRequestRepository.existsById(id)) {
            return;
        }
        int inserted = mergeRequestCommentRepository.insertComment(comment);
        if (inserted > 0) {
            events.publishEvent(new MergeRequestCommentsChangedEvent());
        }
    }

    @Transactional(readOnly = true)
    public List<MergeRequestCommentResponse> getMergeRequestComments(MergeRequestId id) {
        return mergeRequestCommentRepository.findByMergeRequestIdOrderByCreatedAtAscNoteIdAsc(id)
                .stream().map(
                        note -> new MergeRequestCommentResponse(
                                note.getNoteId(),
                                note.getDiscussionId(),
                                note.getAuthorId(),
                                note.getAuthorName(),
                                note.getBody(),
                                note.getCreatedAt(),
                                note.getFilePath(),
                                note.getOldLine(),
                                note.getNewLine(),
                                note.getDiff()
                        )
                ).toList();
    }
}
