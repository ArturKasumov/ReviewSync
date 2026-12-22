package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.*;
import io.github.arturkasumov.reviewsync.dto.AuthorData;
import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.exception.MergeRequestNotFoundException;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.repository.MergeRequestCommentRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestDiscussionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MergeRequestCommentServiceTest {

    @Mock
    private MergeRequestCommentRepository mergeRequestCommentRepository;

    @Mock
    private MergeRequestService mergeRequestService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private MergeRequestDiscussionRepository mergeRequestDiscussionRepository;

    @Mock
    private GitLabUserService gitLabUserService;

    private MergeRequestCommentService sut;

    @BeforeEach
    void setUp() {
        sut = new MergeRequestCommentService(
                mergeRequestCommentRepository,
                mergeRequestService,
                mergeRequestDiscussionRepository,
                gitLabUserService,
                eventPublisher,
                new MergeRequestCommentMapper()
        );
    }

    @Test
    void shouldSaveCommentInExistingDiscussionAndPublishEvent() {
        // Given
        CreateMergeRequestCommentData data = createCommentData("discussion-123");
        MergeRequestCommentEntity stored = createMergeRequestComment();
        when(mergeRequestService.getMergeRequest(9042L)).thenReturn(stored.getMergeRequest());
        when(gitLabUserService.findOrCreateAuthor(data.author())).thenReturn(stored.getAuthor());
        when(mergeRequestDiscussionRepository.findByMergeRequestIdAndGitlabDiscussionId(9042L, "discussion-123"))
                .thenReturn(Optional.of(stored.getDiscussion()));

        // When
        sut.createMergeRequestComment(data);

        // Then
        verify(mergeRequestDiscussionRepository, never()).save(any());
        ArgumentCaptor<MergeRequestCommentEntity> saved = ArgumentCaptor.forClass(MergeRequestCommentEntity.class);
        verify(mergeRequestCommentRepository).save(saved.capture());
        MergeRequestCommentEntity comment = saved.getValue();
        assertThat(comment.isNew()).isTrue();
        assertThat(comment.getId()).isEqualTo(data.id());
        assertThat(comment.getDiscussion()).isSameAs(stored.getDiscussion());
        assertThat(comment.getAuthor()).isSameAs(stored.getAuthor());
        assertThat(comment.getBody()).isEqualTo(data.body());
        assertThat(comment.getCreatedAt()).isEqualTo(data.createdAt());
        assertThat(comment.getFilePath()).isEqualTo(data.diff().filePath());
        assertThat(comment.getOldLine()).isEqualTo(data.diff().oldLine());
        assertThat(comment.getNewLine()).isEqualTo(data.diff().newLine());
        assertThat(comment.getDiff()).isEqualTo(data.diff().text());
        verify(eventPublisher).publishEvent(new MergeRequestCommentsChangedEvent());
    }

    @Test
    void shouldCreateDiscussionWhenMissing() {
        // Given
        String discussionId = "new-thread";
        CreateMergeRequestCommentData data = createCommentData(discussionId);
        MergeRequestCommentEntity stored = createMergeRequestComment();
        MergeRequestEntity request = stored.getMergeRequest();
        when(mergeRequestService.getMergeRequest(9042L)).thenReturn(request);
        when(gitLabUserService.findOrCreateAuthor(data.author())).thenReturn(stored.getAuthor());
        when(mergeRequestDiscussionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        // When
        sut.createMergeRequestComment(data);

        // Then
        verify(mergeRequestDiscussionRepository).findByMergeRequestIdAndGitlabDiscussionId(9042L, discussionId);
        ArgumentCaptor<MergeRequestDiscussionEntity> saved = ArgumentCaptor.forClass(MergeRequestDiscussionEntity.class);
        verify(mergeRequestDiscussionRepository).save(saved.capture());
        assertThat(saved.getValue().getMergeRequest()).isSameAs(request);
        assertThat(saved.getValue().getGitlabDiscussionId()).isEqualTo(discussionId);
        verify(mergeRequestCommentRepository).save(argThat(comment -> comment.getDiscussion() == saved.getValue()));
        verify(eventPublisher).publishEvent(new MergeRequestCommentsChangedEvent());
    }

    @Test
    void shouldIgnoreDuplicateComment() {
        // Given
        CreateMergeRequestCommentData data = createCommentData("discussion-123");
        when(mergeRequestCommentRepository.existsById(data.id())).thenReturn(true);

        // When
        sut.createMergeRequestComment(data);

        // Then
        verify(mergeRequestCommentRepository, never()).save(any());
        verifyNoInteractions(mergeRequestService, mergeRequestDiscussionRepository, gitLabUserService, eventPublisher);
    }

    @Test
    void shouldRejectUnknownMergeRequest() {
        // Given
        CreateMergeRequestCommentData data = createCommentData("discussion-123");
        when(mergeRequestService.getMergeRequest(9042L)).thenThrow(new MergeRequestNotFoundException());

        // When / Then
        assertThatThrownBy(() -> sut.createMergeRequestComment(data)).isInstanceOf(MergeRequestNotFoundException.class);
        verify(mergeRequestCommentRepository, never()).save(any());
        verifyNoInteractions(mergeRequestDiscussionRepository, gitLabUserService, eventPublisher);
    }

    @Test
    void shouldReturnStoredCommentsForRequestedMergeRequest() {
        // Given
        MergeRequestCommentEntity comment = createMergeRequestComment();
        when(
                mergeRequestCommentRepository
                        .findComments(123L, 42L)
        )
                .thenReturn(List.of(comment));

        // When
        List<MergeRequestCommentResponse> result = sut.getMergeRequestComments(123L, 42L);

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
                        .findComments(123L, 42L)
        )
                .thenReturn(List.of());

        // When
        List<MergeRequestCommentResponse> result = sut.getMergeRequestComments(123L, 42L);

        // Then
        assertThat(result).isEmpty();
    }

    private CreateMergeRequestCommentData createCommentData(String discussionId) {
        return new CreateMergeRequestCommentData(
                1L,
                discussionId,
                "Fix validation",
                Instant.EPOCH,
                new CreateMergeRequestCommentData.MergeRequestData(9042L, 123L, 42L),
                new AuthorData(2L, "Reviewer", null),
                new CreateMergeRequestCommentData.DiffData(
                        "src/main/java/UserService.java",
                        10,
                        15,
                        "- old code\n+ new code"
                )
        );
    }

    private MergeRequestCommentEntity createMergeRequestComment() {
        MergeRequestEntity request = new MergeRequestEntity();
        request.setId(9042L);
        request.setProjectId(123L);
        request.setMergeRequestNumber(42L);
        return new MergeRequestCommentEntity(
                1L,
                new MergeRequestDiscussionEntity(null, request, "discussion-123"),
                new GitLabUserEntity(2L, "Reviewer", null, true),
                "Fix validation",
                Instant.EPOCH,
                "src/main/java/UserService.java",
                10,
                15,
                "- old code\n+ new code",
                false
        );
    }
}
