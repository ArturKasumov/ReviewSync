package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.repository.MergeRequestCommentRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MergeRequestCommentServiceTest {

    private final MergeRequestId id = new MergeRequestId(123, 42);

    @Mock
    private MergeRequestCommentRepository mergeRequestCommentRepository;

    @Mock
    private MergeRequestRepository mergeRequestRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private MergeRequestCommentService sut;

    @BeforeEach
    void setUp() {
        sut = new MergeRequestCommentService(
                mergeRequestCommentRepository,
                mergeRequestRepository,
                eventPublisher,
                new MergeRequestCommentMapper()
        );
    }

    @Test
    void shouldPublishEventWhenCommentIsInserted() {
        // Given
        MergeRequestComment comment = createMergeRequestComment();
        when(mergeRequestRepository.existsById(id)).thenReturn(true);
        when(mergeRequestCommentRepository.insertComment(comment)).thenReturn(1);

        // When
        sut.createMergeRequestComment(comment);

        // Then
        verify(mergeRequestCommentRepository).insertComment(comment);
        verify(eventPublisher).publishEvent(new MergeRequestCommentsChangedEvent());
    }

    @Test
    void shouldNotPublishEventWhenCommentIsNotInserted() {
        // Given
        MergeRequestComment comment = createMergeRequestComment();
        when(mergeRequestRepository.existsById(id)).thenReturn(true);
        when(mergeRequestCommentRepository.insertComment(comment)).thenReturn(0);

        // When
        sut.createMergeRequestComment(comment);

        // Then
        verify(mergeRequestCommentRepository).insertComment(comment);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldIgnoreUnknownMergeRequest() {
        // Given
        MergeRequestComment comment = createMergeRequestComment();
        when(mergeRequestRepository.existsById(id)).thenReturn(false);

        // When
        sut.createMergeRequestComment(comment);

        // Then
        verifyNoInteractions(mergeRequestCommentRepository, eventPublisher);
    }

    @Test
    void shouldReturnStoredCommentsForRequestedMergeRequest() {
        // Given
        MergeRequestComment comment = createMergeRequestComment();
        when(
                mergeRequestCommentRepository
                        .findByMergeRequestIdOrderByCreatedAtAscNoteIdAsc(id)
        )
                .thenReturn(List.of(comment));

        // When
        List<MergeRequestCommentResponse> result = sut.getMergeRequestComments(id);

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
        List<MergeRequestCommentResponse> result = sut.getMergeRequestComments(id);

        // Then
        assertThat(result).isEmpty();
    }

    private MergeRequestComment createMergeRequestComment() {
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
