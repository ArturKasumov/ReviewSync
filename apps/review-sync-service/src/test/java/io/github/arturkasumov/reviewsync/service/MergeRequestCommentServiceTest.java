package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.*;
import io.github.arturkasumov.reviewsync.dto.UserData;
import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.exception.MergeRequestNotFoundException;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.repository.MergeRequestCommentRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestDiscussionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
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

    private static final long MERGE_REQUEST_ID = 9042L;
    private static final long PROJECT_ID = 123L;
    private static final long MERGE_REQUEST_NUMBER = 42L;
    private static final long COMMENT_ID = 1L;
    private static final String DISCUSSION_ID = "discussion-123";
    private static final long AUTHOR_ID = 2L;
    private static final String AUTHOR_NAME = "Reviewer";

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

    @Nested
    class CreateMergeRequestComment {

        @Test
        void shouldSaveCommentFromDifferentAuthorInExistingDiscussionAndPublishEvent() {
            // Given
            MergeRequestCommentEntity storedComment = createMergeRequestComment();
            GitLabUserEntity newAuthor = new GitLabUserEntity(3L, "Second Reviewer", null, false);
            CreateMergeRequestCommentData data = new CreateMergeRequestCommentData(
                    10L,
                    DISCUSSION_ID,
                    "I agree with this change, but please add a test",
                    Instant.EPOCH.plusSeconds(60),
                    new CreateMergeRequestCommentData.MergeRequestData(MERGE_REQUEST_ID, PROJECT_ID, MERGE_REQUEST_NUMBER),
                    new UserData(newAuthor.getId(), newAuthor.getName(), newAuthor.getAvatarUrl()),
                    new CreateMergeRequestCommentData.DiffData(
                            "src/main/java/UserService.java",
                            10,
                            15,
                            "- old code\n+ new code"
                    )
            );

            when(mergeRequestCommentRepository.existsById(data.id())).thenReturn(false);
            when(mergeRequestService.getMergeRequest(MERGE_REQUEST_ID))
                    .thenReturn(storedComment.getDiscussion().getMergeRequest());
            when(gitLabUserService.getOrCreateUser(data.author())).thenReturn(newAuthor);
            when(mergeRequestDiscussionRepository.findByMergeRequestIdAndGitlabDiscussionId(MERGE_REQUEST_ID, DISCUSSION_ID))
                    .thenReturn(Optional.of(storedComment.getDiscussion()));

            // When
            sut.createMergeRequestComment(data);

            // Then
            verify(mergeRequestDiscussionRepository, never()).save(any());
            ArgumentCaptor<MergeRequestCommentEntity> savedCommentCaptor = ArgumentCaptor
                    .forClass(MergeRequestCommentEntity.class);
            verify(mergeRequestCommentRepository).save(savedCommentCaptor.capture());
            MergeRequestCommentEntity savedComment = savedCommentCaptor.getValue();
            assertThat(savedComment.isNew()).isTrue();
            assertThat(savedComment.getId()).isEqualTo(data.id()).isNotEqualTo(storedComment.getId());
            assertThat(savedComment.getDiscussion()).isSameAs(storedComment.getDiscussion());
            assertThat(savedComment.getAuthor()).isSameAs(newAuthor);
            assertThat(savedComment.getAuthor().getId()).isNotEqualTo(storedComment.getAuthor().getId());
            assertThat(savedComment.getBody()).isEqualTo(data.body());
            assertThat(savedComment.getCreatedAt()).isEqualTo(data.createdAt());
            assertThat(savedComment.getFilePath()).isEqualTo(data.diff().filePath());
            assertThat(savedComment.getOldLine()).isEqualTo(data.diff().oldLine());
            assertThat(savedComment.getNewLine()).isEqualTo(data.diff().newLine());
            assertThat(savedComment.getDiff()).isEqualTo(data.diff().text());
            verify(eventPublisher).publishEvent(new MergeRequestCommentsChangedEvent());
        }

        @Test
        void shouldSaveFirstCommentInNewDiscussionAndPublishEvent() {
            // Given
            String newDiscussionId = "new-thread";
            CreateMergeRequestCommentData data = createCommentData(newDiscussionId);
            MergeRequestEntity mergeRequest = new MergeRequestEntity();
            mergeRequest.setId(MERGE_REQUEST_ID);
            mergeRequest.setProjectId(PROJECT_ID);
            mergeRequest.setMergeRequestNumber(MERGE_REQUEST_NUMBER);
            GitLabUserEntity author = new GitLabUserEntity(AUTHOR_ID, AUTHOR_NAME, null, false);

            when(mergeRequestCommentRepository.existsById(data.id())).thenReturn(false);
            when(mergeRequestService.getMergeRequest(MERGE_REQUEST_ID)).thenReturn(mergeRequest);
            when(gitLabUserService.getOrCreateUser(data.author())).thenReturn(author);
            when(
                    mergeRequestDiscussionRepository
                            .findByMergeRequestIdAndGitlabDiscussionId(MERGE_REQUEST_ID, newDiscussionId)
            )
                    .thenReturn(Optional.empty());
            when(mergeRequestDiscussionRepository.save(any())).thenAnswer(call -> call.getArgument(0));

            // When
            sut.createMergeRequestComment(data);

            // Then
            verify(mergeRequestDiscussionRepository)
                    .findByMergeRequestIdAndGitlabDiscussionId(MERGE_REQUEST_ID, newDiscussionId);
            ArgumentCaptor<MergeRequestDiscussionEntity> savedDiscussionCaptor = ArgumentCaptor
                    .forClass(MergeRequestDiscussionEntity.class);

            verify(mergeRequestDiscussionRepository).save(savedDiscussionCaptor.capture());
            MergeRequestDiscussionEntity savedDiscussion = savedDiscussionCaptor.getValue();
            assertThat(savedDiscussion.getMergeRequest()).isSameAs(mergeRequest);
            assertThat(savedDiscussion.getGitlabDiscussionId()).isEqualTo(newDiscussionId);

            verify(mergeRequestCommentRepository).save(argThat(comment -> comment.getDiscussion() == savedDiscussion));
            verify(eventPublisher).publishEvent(new MergeRequestCommentsChangedEvent());
        }

        @Test
        void shouldIgnoreDuplicateComment() {
            // Given
            CreateMergeRequestCommentData data = createCommentData(DISCUSSION_ID);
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
            CreateMergeRequestCommentData data = createCommentData(DISCUSSION_ID);
            when(mergeRequestService.getMergeRequest(MERGE_REQUEST_ID)).thenThrow(new MergeRequestNotFoundException());

            // When / Then
            assertThatThrownBy(() -> sut.createMergeRequestComment(data)).isInstanceOf(MergeRequestNotFoundException.class);
            verify(mergeRequestCommentRepository, never()).save(any());
            verifyNoInteractions(mergeRequestDiscussionRepository, gitLabUserService, eventPublisher);
        }
    }

    @Nested
    class GetMergeRequestComments {

        @Test
        void shouldReturnStoredCommentsForRequestedMergeRequest() {
            // Given
            MergeRequestCommentEntity comment = createMergeRequestComment();
            when(
                    mergeRequestCommentRepository
                            .getAllComments(PROJECT_ID, MERGE_REQUEST_NUMBER)
            )
                    .thenReturn(List.of(comment));

            // When
            List<MergeRequestCommentResponse> result = sut.getMergeRequestComments(PROJECT_ID, MERGE_REQUEST_NUMBER);

            // Then
            assertThat(result).containsExactly(
                    new MergeRequestCommentResponse(
                            COMMENT_ID,
                            DISCUSSION_ID,
                            AUTHOR_ID,
                            AUTHOR_NAME,
                            "https://example.com/avatar.png",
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
                            .getAllComments(PROJECT_ID, MERGE_REQUEST_NUMBER)
            )
                    .thenReturn(List.of());

            // When
            List<MergeRequestCommentResponse> result = sut.getMergeRequestComments(PROJECT_ID, MERGE_REQUEST_NUMBER);

            // Then
            assertThat(result).isEmpty();
        }
    }

    private CreateMergeRequestCommentData createCommentData(String discussionId) {
        return new CreateMergeRequestCommentData(
                COMMENT_ID,
                discussionId,
                "Fix validation",
                Instant.EPOCH,
                new CreateMergeRequestCommentData.MergeRequestData(MERGE_REQUEST_ID, PROJECT_ID, MERGE_REQUEST_NUMBER),
                new UserData(AUTHOR_ID, AUTHOR_NAME, null),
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
        request.setId(MERGE_REQUEST_ID);
        request.setProjectId(PROJECT_ID);
        request.setMergeRequestNumber(MERGE_REQUEST_NUMBER);
        return new MergeRequestCommentEntity(
                COMMENT_ID,
                new MergeRequestDiscussionEntity(1L, request, DISCUSSION_ID),
                new GitLabUserEntity(AUTHOR_ID, AUTHOR_NAME, "https://example.com/avatar.png", false),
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
