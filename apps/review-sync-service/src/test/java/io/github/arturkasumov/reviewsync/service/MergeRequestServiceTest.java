package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.dto.MergeRequestCommentAuthor;
import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.domain.*;
import io.github.arturkasumov.reviewsync.dto.UserData;
import io.github.arturkasumov.reviewsync.dto.OpenMergeRequestData;
import io.github.arturkasumov.reviewsync.dto.ProjectData;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import io.github.arturkasumov.reviewsync.dto.ReviewerData;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import io.github.arturkasumov.reviewsync.exception.MergeRequestNotFoundException;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestMapper;
import io.github.arturkasumov.reviewsync.repository.GitLabUserRepository;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import io.github.arturkasumov.reviewsync.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor.SpecificationFluentQuery;

import java.util.function.Function;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus.CLOSE;
import static io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MergeRequestServiceTest {

    private static final long PROJECT_ID = 1L;
    private static final long MERGE_REQUEST_NUMBER = 20L;

    private static final String TITLE = "Add new feature";
    private static final String URL = "https://gitlab.example.com/merge_requests/20";
    private static final String AUTHOR_NAME = "John Doe";
    private static final String AUTHOR_AVATAR_URL = "https://gitlab.example.com/avatar.png";

    private static final PageRequest PAGE_REQUEST = PageRequest.of(0, 20);
    private static final PageRequest SORTED_PAGE_REQUEST = PAGE_REQUEST.withSort(
            Sort.by(
                    Sort.Order.desc(MergeRequestEntity.Fields.mergeRequestNumber),
                    Sort.Order.asc(MergeRequestEntity.Fields.projectId)
            )
    );

    @Mock
    private MergeRequestRepository mergeRequestRepository;

    @Mock
    private GitLabWebhookProperties properties;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private GitLabUserRepository gitLabUserRepository;

    private static final long ID = 9020L;
    private MergeRequestService sut;

    @BeforeEach
    void setUp() {
        when(properties.signingTokens()).thenReturn(
                Map.of(
                        1L, "test_whsec_a8f3c91e7b2d4f60",
                        2L, "test_whsec_b5e2d84f9c1a7630"
                )
        );

        sut = new MergeRequestService(
                mergeRequestRepository,
                projectRepository,
                new GitLabUserService(gitLabUserRepository),
                new MergeRequestMapper(),
                properties,
                eventPublisher
        );
    }

    @Test
    void shouldGetMergeRequestById() {
        // Given
        MergeRequestEntity request = new MergeRequestEntity();
        request.setId(ID);
        when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));

        // When
        MergeRequestEntity result = sut.getMergeRequest(ID);

        // Then
        assertThat(result).isSameAs(request);
    }

    @Test
    void shouldExposeReviewStatesAndCommentsForThisMergeRequest() {
        // Given
        MergeRequestEntity request = new MergeRequestEntity();
        request.setAuthor(new GitLabUserEntity(1L, "Anna", null));
        request.setId(ID);
        request.getReviewers().put(new GitLabUserEntity(4L, "Max", null), ReviewerState.REVIEW_STARTED);
        request.getReviewers().put(new GitLabUserEntity(3L, "Sam", null), ReviewerState.APPROVED);
        request.getReviewers().put(new GitLabUserEntity(2L, "Leo", null), ReviewerState.REQUESTED_CHANGES);

        // When
        var response = new MergeRequestMapper().toMergeRequestResponse(
                request,
                Set.of(
                        new MergeRequestCommentAuthor(ID, 4L), new MergeRequestCommentAuthor(ID + 1, 2L),
                        new MergeRequestCommentAuthor(ID, 3L)
                )
        );

        // Then
        assertThat(response.reviewers()).containsExactly(
                new MergeRequestResponse.ReviewerResponse(2L, "Leo", null, ReviewerState.REQUESTED_CHANGES, false),
                new MergeRequestResponse.ReviewerResponse(3L, "Sam", null, ReviewerState.APPROVED, true),
                new MergeRequestResponse.ReviewerResponse(4L, "Max", null, ReviewerState.REVIEW_STARTED, true)
        );
    }

    @Test
    void shouldReplaceReviewersWithoutChangingExistingProfiles() {
        // Given
        MergeRequestEntity request = new MergeRequestEntity();
        request.setProjectId(PROJECT_ID);
        request.getReviewers().put(new GitLabUserEntity(2L, "Leo", null), ReviewerState.APPROVED);
        GitLabUserEntity user = new GitLabUserEntity(3L, "Sam", null);
        when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));
        when(gitLabUserRepository.findById(3L)).thenReturn(Optional.of(user));
        ReviewerData reviewer = new ReviewerData(new UserData(3L, "Sam Lee", AUTHOR_AVATAR_URL), null);

        // When
        sut.updateReviewers(PROJECT_ID, ID, List.of(reviewer));
        sut.updateReviewers(PROJECT_ID, ID, List.of(reviewer));

        // Then
        assertThat(request.getReviewers()).containsExactlyEntriesOf(Map.of(user, ReviewerState.UNREVIEWED));
        assertThat(user.getName()).isEqualTo("Sam");
        assertThat(user.getAvatarUrl()).isNull();
        verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
    }

    @Test
    void shouldPublishOnlyForReviewerStateChanges() {
        // Given
        MergeRequestEntity request = new MergeRequestEntity();
        request.setProjectId(PROJECT_ID);
        GitLabUserEntity user = new GitLabUserEntity(3L, "Sam", AUTHOR_AVATAR_URL);
        request.getReviewers().put(user, ReviewerState.UNREVIEWED);
        when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));
        when(gitLabUserRepository.findById(3L)).thenReturn(Optional.of(user));

        // When
        sut.updateReviewers(
                PROJECT_ID, ID, List.of(new ReviewerData(new UserData(3L, "Sam Lee", null), ReviewerState.UNREVIEWED))
        );
        sut.updateReviewers(
                PROJECT_ID, ID, List.of(new ReviewerData(new UserData(3L, "Sam Lee", null), ReviewerState.APPROVED))
        );

        // Then
        assertThat(request.getReviewers()).containsEntry(user, ReviewerState.APPROVED);
        assertThat(user.getName()).isEqualTo("Sam");
        assertThat(user.getAvatarUrl()).isEqualTo(AUTHOR_AVATAR_URL);
        verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
    }

    @Nested
    class MergeRequestOperations {

        @Test
        void shouldInsertMergeRequestAndPublishEventWhenOpened() {
            // Given
            OpenMergeRequestData data = createOpenMergeRequestData();

            when(gitLabUserRepository.save(any())).thenAnswer(call -> call.getArgument(0));

            // When
            sut.openMergeRequest(data);

            // Then
            ArgumentCaptor<ProjectEntity> savedProject = ArgumentCaptor.forClass(ProjectEntity.class);
            verify(projectRepository).save(savedProject.capture());
            ProjectEntity project = savedProject.getValue();
            assertThat(project.isNew()).isTrue();
            assertThat(project.getId()).isEqualTo(PROJECT_ID);
            assertThat(project.getName()).isEqualTo("Demo");

            ArgumentCaptor<MergeRequestEntity> saved = ArgumentCaptor.forClass(MergeRequestEntity.class);
            verify(mergeRequestRepository).save(saved.capture());
            MergeRequestEntity request = saved.getValue();
            assertThat(request.getId()).isEqualTo(ID);
            assertThat(request.isNew()).isTrue();
            assertThat(request.getProjectId()).isEqualTo(PROJECT_ID);
            assertThat(request.getMergeRequestNumber()).isEqualTo(MERGE_REQUEST_NUMBER);
            assertThat(request.getTitle()).isEqualTo(TITLE);
            assertThat(request.getUrl()).isEqualTo(URL);
            assertThat(request.getStatus()).isEqualTo(OPEN);
            assertThat(request.getAuthor().isNew()).isTrue();
            assertThat(request.getAuthor().getId()).isEqualTo(55L);
            assertThat(request.getAuthor().getName()).isEqualTo(AUTHOR_NAME);
            assertThat(request.getAuthor().getAvatarUrl()).isEqualTo(AUTHOR_AVATAR_URL);
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldReuseExistingProjectAndAuthorWithoutUpdatingThem() {
            // Given
            GitLabUserEntity author = new GitLabUserEntity(55L, "Old", null, false);
            when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
            when(gitLabUserRepository.findById(55L)).thenReturn(Optional.of(author));

            // When
            sut.openMergeRequest(createOpenMergeRequestData());

            // Then
            verify(projectRepository).existsById(PROJECT_ID);
            verifyNoMoreInteractions(projectRepository);
            assertThat(author.getName()).isEqualTo("Old");
            assertThat(author.getAvatarUrl()).isNull();
            verify(mergeRequestRepository).save(argThat(request -> request.getAuthor() == author));
            verify(gitLabUserRepository, never()).save(any());
        }

        @Test
        void shouldCloseManagedRequestAndPublishEventOnce() {
            // Given
            MergeRequestEntity request = new MergeRequestEntity();
            request.setStatus(OPEN);
            request.setTitle("Original title");
            request.setUrl("https://gitlab.example.com/original");
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));

            // When
            sut.closeMergeRequest(ID);
            assertThatThrownBy(() -> sut.closeMergeRequest(ID)).isInstanceOf(IllegalStateException.class);

            // Then
            assertThat(request.getStatus()).isEqualTo(CLOSE);
            assertThat(request.getTitle()).isEqualTo("Original title");
            assertThat(request.getUrl()).isEqualTo("https://gitlab.example.com/original");
            verify(mergeRequestRepository, never()).save(any());
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldPublishOnlyOneStatusChangeForRepeatedMerge() {
            // Given
            MergeRequestEntity request = new MergeRequestEntity();
            request.setStatus(OPEN);
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));

            // When
            sut.mergeMergeRequest(ID);
            sut.mergeMergeRequest(ID);

            // Then
            assertThat(request.getStatus()).isEqualTo(GitLabMergeRequestStatus.MERGE);
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldIgnoreDuplicateOpen() {
            // Given
            when(mergeRequestRepository.existsById(ID)).thenReturn(true);

            // When
            sut.openMergeRequest(createOpenMergeRequestData());

            // Then
            verify(mergeRequestRepository, never()).save(any());
            verifyNoInteractions(projectRepository, gitLabUserRepository, eventPublisher);
        }

        @Test
        void shouldRejectCloseForUnknownRequest() {
            // Given
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> sut.closeMergeRequest(ID)).isInstanceOf(MergeRequestNotFoundException.class);
            verify(mergeRequestRepository, never()).save(any());
            verifyNoInteractions(projectRepository, gitLabUserRepository, eventPublisher);
        }

        @Test
        void shouldPropagateExceptionWhenRepositoryFails() {
            // Given
            OpenMergeRequestData data = createOpenMergeRequestData();
            Exception exception = new IllegalStateException("Database error");
            when(mergeRequestRepository.save(any())).thenThrow(exception);

            // When / Then
            assertThatThrownBy(() -> sut.openMergeRequest(data))
                    .isSameAs(exception);

            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class GetMergeRequestsEntity {

        @Mock
        private SpecificationFluentQuery<MergeRequestEntity> query;

        private void mockSearch(Slice<MergeRequestEntity> result) {
            when(query.slice(SORTED_PAGE_REQUEST)).thenReturn(result);
            when(
                    mergeRequestRepository.findBy(
                            ArgumentMatchers.<Specification<MergeRequestEntity>>any(), any()
                    )
            ).thenAnswer(invocation -> {
                Function<SpecificationFluentQuery<MergeRequestEntity>, Slice<MergeRequestEntity>> search = invocation
                        .getArgument(1);
                return search.apply(query);
            });
        }

        @Test
        void shouldReturnMappedMergeRequests() {
            // Given
            MergeRequestEntity mergeRequest = createMergeRequest(OPEN);

            mockSearch(new SliceImpl<>(List.of(mergeRequest), SORTED_PAGE_REQUEST, false));

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(OPEN, null, null, PAGE_REQUEST);

            // Then
            assertThat(response.mergeRequests())
                    .containsExactly(
                            new MergeRequestResponse(
                                    ID,
                                    PROJECT_ID,
                                    "ReviewSync",
                                    MERGE_REQUEST_NUMBER,
                                    TITLE,
                                    URL,
                                    AUTHOR_NAME,
                                    AUTHOR_AVATAR_URL,
                                    OPEN,
                                    List.of()
                            )
                    );

            assertThat(response.hasNextPage()).isFalse();

            verify(query).slice(SORTED_PAGE_REQUEST);
        }

        @Test
        void shouldReturnEmptyPageWhenNoMergeRequestsExist() {
            // Given
            mockSearch(new SliceImpl<>(List.of(), SORTED_PAGE_REQUEST, false));

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(OPEN, null, null, PAGE_REQUEST);

            // Then
            assertThat(response.mergeRequests()).isEmpty();
            assertThat(response.hasNextPage()).isFalse();
        }

        @Test
        void shouldIndicateNextPageWhenMoreMergeRequestsExist() {
            // Given
            MergeRequestEntity mergeRequest = createMergeRequest(OPEN);

            mockSearch(new SliceImpl<>(List.of(mergeRequest), SORTED_PAGE_REQUEST, true));

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(OPEN, null, null, PAGE_REQUEST);

            // Then
            assertThat(response.hasNextPage()).isTrue();
        }

        @Test
        void shouldPropagateExceptionWhenRepositoryFails() {
            // Given
            Exception exception = new IllegalStateException("Database error");

            when(
                    mergeRequestRepository.findBy(
                            ArgumentMatchers.<Specification<MergeRequestEntity>>any(), any()
                    )
            ).thenThrow(exception);

            // When / Then
            assertThatThrownBy(
                    () -> sut.getMergeRequests(OPEN, null, null, PAGE_REQUEST)
            ).isSameAs(exception);
        }
    }

    private OpenMergeRequestData createOpenMergeRequestData() {
        return new OpenMergeRequestData(
                ID,
                MERGE_REQUEST_NUMBER,
                TITLE,
                URL,
                new ProjectData(PROJECT_ID, "Demo", URL),
                new UserData(55L, AUTHOR_NAME, AUTHOR_AVATAR_URL),
                List.of()
        );
    }

    private MergeRequestEntity createMergeRequest(GitLabMergeRequestStatus status) {
        MergeRequestEntity mergeRequest = mock(MergeRequestEntity.class, RETURNS_DEEP_STUBS);

        when(mergeRequest.getReviewers()).thenReturn(Map.of());
        when(mergeRequest.getProjectId()).thenReturn(PROJECT_ID);
        when(mergeRequest.getProject().getName()).thenReturn("ReviewSync");
        when(mergeRequest.getId()).thenReturn(ID);
        when(mergeRequest.getMergeRequestNumber()).thenReturn(MERGE_REQUEST_NUMBER);
        when(mergeRequest.getTitle()).thenReturn(TITLE);
        when(mergeRequest.getUrl()).thenReturn(URL);
        when(mergeRequest.getAuthor().getName()).thenReturn(AUTHOR_NAME);
        when(mergeRequest.getAuthor().getAvatarUrl()).thenReturn(AUTHOR_AVATAR_URL);
        when(mergeRequest.getStatus()).thenReturn(status);

        return mergeRequest;
    }
}
