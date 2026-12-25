package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.domain.ProjectEntity;
import io.github.arturkasumov.reviewsync.dto.*;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import io.github.arturkasumov.reviewsync.exception.MergeRequestNotFoundException;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestMapper;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import static io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus.CLOSE;
import static io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MergeRequestServiceTest {

    private static final long ID = 9020L;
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
    private GitLabUserService gitLabUserService;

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
                gitLabUserService,
                new MergeRequestMapper(),
                properties,
                eventPublisher
        );
    }

    @Nested
    class OpenMergeRequest {

        @Test
        void shouldInsertMergeRequestAndPublishEventWhenOpened() {
            // Given
            OpenMergeRequestData data = createOpenMergeRequestData();

            GitLabUserEntity author = new GitLabUserEntity(55L, AUTHOR_NAME, AUTHOR_AVATAR_URL);
            when(gitLabUserService.getOrCreateUser(data.author())).thenReturn(author);

            // When
            sut.openMergeRequest(data);

            // Then
            ArgumentCaptor<ProjectEntity> savedProjectCaptor = ArgumentCaptor.forClass(ProjectEntity.class);
            verify(projectRepository).save(savedProjectCaptor.capture());
            ProjectEntity savedProject = savedProjectCaptor.getValue();
            assertThat(savedProject.isNew()).isTrue();
            assertThat(savedProject.getId()).isEqualTo(PROJECT_ID);
            assertThat(savedProject.getName()).isEqualTo("Demo");

            ArgumentCaptor<MergeRequestEntity> savedMergeRequestCaptor = ArgumentCaptor.forClass(MergeRequestEntity.class);
            verify(mergeRequestRepository).save(savedMergeRequestCaptor.capture());
            MergeRequestEntity savedMergeRequest = savedMergeRequestCaptor.getValue();
            assertThat(savedMergeRequest.getId()).isEqualTo(ID);
            assertThat(savedMergeRequest.isNew()).isTrue();
            assertThat(savedMergeRequest.getProjectId()).isEqualTo(PROJECT_ID);
            assertThat(savedMergeRequest.getMergeRequestNumber()).isEqualTo(MERGE_REQUEST_NUMBER);
            assertThat(savedMergeRequest.getTitle()).isEqualTo(TITLE);
            assertThat(savedMergeRequest.getUrl()).isEqualTo(URL);
            assertThat(savedMergeRequest.getStatus()).isEqualTo(OPEN);
            assertThat(savedMergeRequest.getAuthor().isNew()).isTrue();
            assertThat(savedMergeRequest.getAuthor().getId()).isEqualTo(55L);
            assertThat(savedMergeRequest.getAuthor().getName()).isEqualTo(AUTHOR_NAME);
            assertThat(savedMergeRequest.getAuthor().getAvatarUrl()).isEqualTo(AUTHOR_AVATAR_URL);
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldReuseExistingProjectAndAuthorWithoutUpdatingThem() {
            // Given
            OpenMergeRequestData data = createOpenMergeRequestData();
            GitLabUserEntity author = new GitLabUserEntity(55L, "Old", null, false);
            when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);
            when(gitLabUserService.getOrCreateUser(data.author())).thenReturn(author);

            // When
            sut.openMergeRequest(data);

            // Then
            verify(projectRepository).existsById(PROJECT_ID);
            verifyNoMoreInteractions(projectRepository);

            verify(mergeRequestRepository).save(argThat(request -> request.getAuthor() == author));
            verify(gitLabUserService).getOrCreateUser(data.author());
        }

        @Test
        void shouldIgnoreDuplicateOpen() {
            // Given
            when(mergeRequestRepository.existsById(ID)).thenReturn(true);

            // When
            sut.openMergeRequest(createOpenMergeRequestData());

            // Then
            verify(mergeRequestRepository, never()).save(any());
            verifyNoInteractions(projectRepository, gitLabUserService, eventPublisher);
        }

        @Test
        void shouldPropagateExceptionWhenRepositoryFails() {
            // Given
            OpenMergeRequestData data = createOpenMergeRequestData();
            Exception exception = new IllegalStateException("Database error");
            when(gitLabUserService.getOrCreateUser(data.author()))
                    .thenReturn(new GitLabUserEntity(55L, AUTHOR_NAME, AUTHOR_AVATAR_URL));
            when(mergeRequestRepository.save(any())).thenThrow(exception);

            // When / Then
            assertThatThrownBy(() -> sut.openMergeRequest(data))
                    .isSameAs(exception);

            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class CloseMergeRequest {

        @Test
        void shouldCloseMergeRequestAndPublishEvent() {
            // Given
            MergeRequestEntity mergeRequest = new MergeRequestEntity();
            mergeRequest.setStatus(OPEN);
            mergeRequest.setTitle("Original title");
            mergeRequest.setUrl("https://gitlab.example.com/original");
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(mergeRequest));

            // When
            sut.closeMergeRequest(ID);

            // Then
            assertThat(mergeRequest.getStatus()).isEqualTo(CLOSE);
            assertThat(mergeRequest.getTitle()).isEqualTo("Original title");
            assertThat(mergeRequest.getUrl()).isEqualTo("https://gitlab.example.com/original");
            verify(mergeRequestRepository, never()).save(any());
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldRejectClosingAlreadyClosedMergeRequest() {
            // Given
            MergeRequestEntity mergeRequest = new MergeRequestEntity();
            mergeRequest.setStatus(CLOSE);
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(mergeRequest));

            // When / Then
            assertThatThrownBy(() -> sut.closeMergeRequest(ID)).isInstanceOf(IllegalStateException.class);

            assertThat(mergeRequest.getStatus()).isEqualTo(CLOSE);
            verify(mergeRequestRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void shouldRejectCloseForUnknownRequest() {
            // Given
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> sut.closeMergeRequest(ID)).isInstanceOf(MergeRequestNotFoundException.class);
            verify(mergeRequestRepository, never()).save(any());
            verifyNoInteractions(projectRepository, gitLabUserService, eventPublisher);
        }
    }

    @Nested
    class MergeMergeRequest {

        @Test
        void shouldMergeMergeRequestAndPublishEvent() {
            // Given
            MergeRequestEntity mergeRequest = new MergeRequestEntity();
            mergeRequest.setStatus(OPEN);
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(mergeRequest));

            // When
            sut.mergeMergeRequest(ID);

            // Then
            assertThat(mergeRequest.getStatus()).isEqualTo(GitLabMergeRequestStatus.MERGE);
            verify(mergeRequestRepository, never()).save(any());
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldRejectMergingAlreadyMergedMergeRequest() {
            // Given
            MergeRequestEntity mergeRequest = new MergeRequestEntity();
            mergeRequest.setStatus(GitLabMergeRequestStatus.MERGE);
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(mergeRequest));

            // When / Then
            assertThatThrownBy(() -> sut.mergeMergeRequest(ID)).isInstanceOf(IllegalStateException.class);
            assertThat(mergeRequest.getStatus()).isEqualTo(GitLabMergeRequestStatus.MERGE);
            verify(mergeRequestRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class UpdateReviewers {

        @Test
        void shouldReplaceReviewersAndPublishEvent() {
            // Given
            MergeRequestEntity request = new MergeRequestEntity();
            request.setProjectId(PROJECT_ID);
            request.getReviewers().put(new GitLabUserEntity(2L, "Leo", null), ReviewerState.APPROVED);

            GitLabUserEntity sam = new GitLabUserEntity(3L, "Sam", null);

            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));
            ReviewerData reviewer = new ReviewerData(new UserData(3L, "Sam", null), null);
            when(gitLabUserService.getOrCreateUser(reviewer.user())).thenReturn(sam);

            // When
            sut.updateReviewers(ID, List.of(reviewer));

            // Then
            assertThat(request.getReviewers()).containsExactlyEntriesOf(Map.of(sam, ReviewerState.UNREVIEWED));
            verify(eventPublisher).publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldNotPublishEventWhenReviewersUnchanged() {
            // Given
            MergeRequestEntity request = new MergeRequestEntity();
            request.setProjectId(PROJECT_ID);
            GitLabUserEntity sam = new GitLabUserEntity(3L, "Sam", null);
            request.getReviewers().put(sam, ReviewerState.UNREVIEWED);

            ReviewerData reviewer = new ReviewerData(new UserData(3L, "Sam", null), ReviewerState.UNREVIEWED);
            when(mergeRequestRepository.findById(ID)).thenReturn(Optional.of(request));
            when(gitLabUserService.getOrCreateUser(reviewer.user())).thenReturn(sam);

            // When
            sut.updateReviewers(ID, List.of(reviewer));

            // Then
            assertThat(request.getReviewers()).containsExactlyEntriesOf(Map.of(sam, ReviewerState.UNREVIEWED));
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class GetMergeRequest {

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
    }

    @Nested
    class GetMergeRequests {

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
        void shouldReturnMergeRequestWithReviewerStatesAndCommentFlags() {
            // Given
            MergeRequestEntity request = new MergeRequestEntity();
            request.setAuthor(new GitLabUserEntity(1L, "Anna", null));
            request.setId(ID);
            request.setProjectId(PROJECT_ID);
            ReflectionTestUtils.setField(request, "project", new ProjectEntity(PROJECT_ID, "ReviewSync", URL, false));
            request.getReviewers().put(new GitLabUserEntity(4L, "Max", null), ReviewerState.REVIEW_STARTED);
            request.getReviewers().put(new GitLabUserEntity(3L, "Sam", null), ReviewerState.APPROVED);
            request.getReviewers().put(new GitLabUserEntity(2L, "Leo", null), ReviewerState.REQUESTED_CHANGES);

            mockSearch(new SliceImpl<>(List.of(request), SORTED_PAGE_REQUEST, false));
            when(mergeRequestRepository.findCommentAuthors(List.of(ID))).thenReturn(
                    Set.of(
                            new MergeRequestCommentAuthor(ID, 4L), new MergeRequestCommentAuthor(ID + 1, 2L),
                            new MergeRequestCommentAuthor(ID, 3L)
                    )
            );

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(
                    new MergeRequestSearchCriteria(OPEN, null, null), PAGE_REQUEST
            );

            // Then
            assertThat(response.mergeRequests()).hasSize(1);
            assertThat(response.mergeRequests().getFirst().reviewers()).containsExactly(
                    new MergeRequestResponse.ReviewerResponse(2L, "Leo", null, ReviewerState.REQUESTED_CHANGES, false),
                    new MergeRequestResponse.ReviewerResponse(4L, "Max", null, ReviewerState.REVIEW_STARTED, true),
                    new MergeRequestResponse.ReviewerResponse(3L, "Sam", null, ReviewerState.APPROVED, true)
            );
        }

        @Test
        void shouldReturnEmptyPageWhenNoMergeRequestsExist() {
            // Given
            mockSearch(new SliceImpl<>(List.of(), SORTED_PAGE_REQUEST, false));

            // When
            MergeRequestPageResponse response = sut
                    .getMergeRequests(new MergeRequestSearchCriteria(OPEN, null, null), PAGE_REQUEST);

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
            MergeRequestPageResponse response = sut
                    .getMergeRequests(new MergeRequestSearchCriteria(OPEN, null, null), PAGE_REQUEST);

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
                    () -> sut.getMergeRequests(new MergeRequestSearchCriteria(OPEN, null, null), PAGE_REQUEST)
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
