package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.domain.MergeRequest;
import io.github.arturkasumov.reviewsync.dto.MergeRequestStatusChange;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.util.List;
import java.util.Map;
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
    private static final long MERGE_REQUEST_ID = 20L;

    private static final String TITLE = "Add new feature";
    private static final String URL = "https://gitlab.example.com/merge_requests/20";
    private static final String AUTHOR_NAME = "John Doe";
    private static final String AUTHOR_AVATAR_URL = "https://gitlab.example.com/avatar.png";

    private static final Set<Long> PROJECT_IDS = Set.of(1L, 2L);
    private static final PageRequest PAGE_REQUEST = PageRequest.of(0, 20);

    @Mock
    private MergeRequestRepository repository;

    @Mock
    private GitLabWebhookProperties properties;

    @Mock
    private ApplicationEventPublisher eventPublisher;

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
                repository,
                properties,
                eventPublisher
        );
    }

    @Nested
    class ApplyStatusChange {

        @Test
        void shouldInsertMergeRequestAndPublishEventWhenOpened() {
            // Given
            MergeRequestStatusChange change = createStatusChange(OPEN);

            when(
                    repository.insertOpened(
                            PROJECT_ID,
                            MERGE_REQUEST_ID,
                            TITLE,
                            URL,
                            AUTHOR_NAME,
                            AUTHOR_AVATAR_URL
                    )
            ).thenReturn(1);

            // When
            sut.applyStatusChange(change);

            // Then
            verify(repository).insertOpened(
                    PROJECT_ID,
                    MERGE_REQUEST_ID,
                    TITLE,
                    URL,
                    AUTHOR_NAME,
                    AUTHOR_AVATAR_URL
            );

            verify(eventPublisher)
                    .publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldCloseMergeRequestAndPublishEventWhenClosed() {
            // Given
            MergeRequestStatusChange change = createStatusChange(CLOSE);

            when(
                    repository.closeOpened(
                            PROJECT_ID,
                            MERGE_REQUEST_ID,
                            TITLE,
                            URL
                    )
            ).thenReturn(1);

            // When
            sut.applyStatusChange(change);

            // Then
            verify(repository).closeOpened(
                    PROJECT_ID,
                    MERGE_REQUEST_ID,
                    TITLE,
                    URL
            );

            verify(eventPublisher)
                    .publishEvent(any(MergeRequestStatusChangedEvent.class));
        }

        @Test
        void shouldNotPublishEventWhenMergeRequestIsNotOpened() {
            // Given
            MergeRequestStatusChange change = createStatusChange(OPEN);

            when(
                    repository.insertOpened(
                            PROJECT_ID,
                            MERGE_REQUEST_ID,
                            TITLE,
                            URL,
                            AUTHOR_NAME,
                            AUTHOR_AVATAR_URL
                    )
            ).thenReturn(0);

            // When
            sut.applyStatusChange(change);

            // Then
            verify(repository).insertOpened(
                    PROJECT_ID,
                    MERGE_REQUEST_ID,
                    TITLE,
                    URL,
                    AUTHOR_NAME,
                    AUTHOR_AVATAR_URL
            );

            verifyNoInteractions(eventPublisher);
        }

        @Test
        void shouldNotPublishEventWhenMergeRequestIsNotClosed() {
            // Given
            MergeRequestStatusChange change = createStatusChange(CLOSE);

            when(
                    repository.closeOpened(
                            PROJECT_ID,
                            MERGE_REQUEST_ID,
                            TITLE,
                            URL
                    )
            ).thenReturn(0);

            // When
            sut.applyStatusChange(change);

            // Then
            verify(repository).closeOpened(
                    PROJECT_ID,
                    MERGE_REQUEST_ID,
                    TITLE,
                    URL
            );

            verifyNoInteractions(eventPublisher);
        }

        @Test
        void shouldPropagateExceptionWhenRepositoryFails() {
            // Given
            MergeRequestStatusChange change = createStatusChange(OPEN);
            Exception exception = new IllegalStateException("Database error");

            when(
                    repository.insertOpened(
                            PROJECT_ID,
                            MERGE_REQUEST_ID,
                            TITLE,
                            URL,
                            AUTHOR_NAME,
                            AUTHOR_AVATAR_URL
                    )
            ).thenThrow(exception);

            // When / Then
            assertThatThrownBy(() -> sut.applyStatusChange(change))
                    .isSameAs(exception);

            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class GetMergeRequests {

        @Test
        void shouldReturnMappedMergeRequests() {
            // Given
            MergeRequest mergeRequest = createMergeRequest(OPEN);

            when(
                    repository.findByProjectsAndStatus(
                            PROJECT_IDS,
                            OPEN,
                            PAGE_REQUEST
                    )
            ).thenReturn(
                    new SliceImpl<>(
                            List.of(mergeRequest),
                            PAGE_REQUEST,
                            false
                    )
            );

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(OPEN, PAGE_REQUEST);

            // Then
            assertThat(response.mergeRequests())
                    .containsExactly(
                            new MergeRequestResponse(
                                    PROJECT_ID,
                                    MERGE_REQUEST_ID,
                                    TITLE,
                                    URL,
                                    AUTHOR_NAME,
                                    AUTHOR_AVATAR_URL,
                                    OPEN
                            )
                    );

            assertThat(response.hasNextPage()).isFalse();

            verify(repository).findByProjectsAndStatus(
                    PROJECT_IDS,
                    OPEN,
                    PAGE_REQUEST
            );
        }

        @Test
        void shouldReturnEmptyPageWhenNoMergeRequestsExist() {
            // Given
            when(
                    repository.findByProjectsAndStatus(
                            PROJECT_IDS,
                            OPEN,
                            PAGE_REQUEST
                    )
            ).thenReturn(
                    new SliceImpl<>(
                            List.of(),
                            PAGE_REQUEST,
                            false
                    )
            );

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(OPEN, PAGE_REQUEST);

            // Then
            assertThat(response.mergeRequests()).isEmpty();
            assertThat(response.hasNextPage()).isFalse();
        }

        @Test
        void shouldIndicateNextPageWhenMoreMergeRequestsExist() {
            // Given
            MergeRequest mergeRequest = createMergeRequest(OPEN);

            when(
                    repository.findByProjectsAndStatus(
                            PROJECT_IDS,
                            OPEN,
                            PAGE_REQUEST
                    )
            ).thenReturn(
                    new SliceImpl<>(
                            List.of(mergeRequest),
                            PAGE_REQUEST,
                            true
                    )
            );

            // When
            MergeRequestPageResponse response = sut.getMergeRequests(OPEN, PAGE_REQUEST);

            // Then
            assertThat(response.hasNextPage()).isTrue();
        }

        @Test
        void shouldPropagateExceptionWhenRepositoryFails() {
            // Given
            Exception exception = new IllegalStateException("Database error");

            when(
                    repository.findByProjectsAndStatus(
                            PROJECT_IDS,
                            OPEN,
                            PAGE_REQUEST
                    )
            ).thenThrow(exception);

            // When / Then
            assertThatThrownBy(
                    () -> sut.getMergeRequests(OPEN, PAGE_REQUEST)
            ).isSameAs(exception);
        }
    }

    private MergeRequestStatusChange createStatusChange(GitLabMergeRequestStatus status) {
        MergeRequestStatusChange change = mock(MergeRequestStatusChange.class);

        when(change.projectId()).thenReturn(PROJECT_ID);
        when(change.mergeRequestId()).thenReturn(MERGE_REQUEST_ID);
        when(change.title()).thenReturn(TITLE);
        when(change.url()).thenReturn(URL);
        when(change.status()).thenReturn(status);

        if (OPEN.equals(status)) {
            when(change.authorName()).thenReturn(AUTHOR_NAME);
            when(change.authorAvatarUrl()).thenReturn(AUTHOR_AVATAR_URL);
        }

        return change;
    }

    private MergeRequest createMergeRequest(GitLabMergeRequestStatus status) {
        MergeRequest mergeRequest = mock(MergeRequest.class, RETURNS_DEEP_STUBS);

        when(mergeRequest.getId().getProjectId()).thenReturn(PROJECT_ID);
        when(mergeRequest.getId().getMergeRequestId()).thenReturn(MERGE_REQUEST_ID);
        when(mergeRequest.getTitle()).thenReturn(TITLE);
        when(mergeRequest.getUrl()).thenReturn(URL);
        when(mergeRequest.getAuthorName()).thenReturn(AUTHOR_NAME);
        when(mergeRequest.getAuthorAvatarUrl()).thenReturn(AUTHOR_AVATAR_URL);
        when(mergeRequest.getStatus()).thenReturn(status);

        return mergeRequest;
    }
}
