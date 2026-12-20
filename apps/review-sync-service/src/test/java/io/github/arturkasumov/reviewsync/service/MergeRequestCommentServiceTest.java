package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.repository.MergeRequestCommentRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MergeRequestCommentServiceTest {

    private final MergeRequestId id = new MergeRequestId(123, 42);

    private final MergeRequestCommentRepository mergeRequestCommentRepository = mock(MergeRequestCommentRepository.class);

    private final MergeRequestRepository mergeRequestRepository = mock(MergeRequestRepository.class);

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

    private final MergeRequestCommentService sut = new MergeRequestCommentService(
            mergeRequestCommentRepository,
            mergeRequestRepository,
            eventPublisher
    );

    @Test
    void shouldPublishEventWhenCommentIsInserted() {
        // Given
        var comment = createComment();
        when(mergeRequestRepository.existsById(id)).thenReturn(true);
        when(mergeRequestCommentRepository.insertComment(comment)).thenReturn(1);

        // When
        sut.createComment(comment);

        // Then
        verify(mergeRequestCommentRepository).insertComment(comment);
        verify(eventPublisher).publishEvent(new MergeRequestCommentsChangedEvent());
    }

    @Test
    void shouldNotPublishEventWhenCommentIsNotInserted() {
        // Given
        var comment = createComment();
        when(mergeRequestRepository.existsById(id)).thenReturn(true);
        when(mergeRequestCommentRepository.insertComment(comment)).thenReturn(0);

        // When
        sut.createComment(comment);

        // Then
        verify(mergeRequestCommentRepository).insertComment(comment);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldIgnoreUnknownMergeRequest() {
        // Given
        var comment = createComment();
        when(mergeRequestRepository.existsById(id)).thenReturn(false);

        // When
        sut.createComment(comment);

        // Then
        verifyNoInteractions(mergeRequestCommentRepository, eventPublisher);
    }

    @Test
    void shouldReturnStoredCommentsForRequestedMergeRequest() {
        // Given
        var comment = createComment();
        when(
                mergeRequestCommentRepository
                        .findByMergeRequestIdOrderByCreatedAtAscNoteIdAsc(id)
        )
                .thenReturn(List.of(comment));

        // When
        var result = sut.getMergeRequestComments(id);

        // Then
        assertThat(result).containsExactly(
                new MergeRequestCommentResponse(
                        1L,
                        "discussion-123",
                        2L,
                        "Reviewer",
                        "Fix validation",
                        Instant.EPOCH,
                        "src/main/java/UserService.java",
                        10,
                        15,
                        "- old code\n+ new code"
                )
        );
    }

    @Test
    void shouldReturnEmptyListWhenMergeRequestHasNoComments() {
        // Given
        when(
                mergeRequestCommentRepository
                        .findByMergeRequestIdOrderByCreatedAtAscNoteIdAsc(id)
        )
                .thenReturn(List.of());

        // When
        var result = sut.getMergeRequestComments(id);

        // Then
        assertThat(result).isEmpty();
    }

    private MergeRequestComment createComment() {
        return new MergeRequestComment(
                1L,
                id,
                "discussion-123",
                2,
                "Reviewer",
                "Fix validation",
                Instant.EPOCH,
                "src/main/java/UserService.java",
                10,
                15,
                "- old code\n+ new code"
        );
    }
}
