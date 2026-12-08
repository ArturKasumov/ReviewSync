package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.domain.MergeRequest;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.MergeRequestStatusChange;
import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.repository.MergeRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus.CLOSE;
import static io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MergeRequestServiceTest {

    private static final long PROJECT_ID = 123L;
    private static final long OTHER_PROJECT_ID = 456L;
    private static final long MERGE_REQUEST_ID = 42L;
    private static final String TITLE = "Some test title.";
    private static final String URL = "https://gitlab.example.com/team/board/-/merge_requests/42";
    private static final String AUTHOR_NAME = "Alex Garcia";
    private static final String AUTHOR_AVATAR_URL = "https://gitlab.example.com/avatars/alex.png";

    @Mock
    private MergeRequestRepository repository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private MergeRequestService sut;

    @BeforeEach
    void setup() {
        GitLabWebhookProperties properties = new GitLabWebhookProperties(Map.of(
                PROJECT_ID, "test-token-123",
                OTHER_PROJECT_ID, "test-token-456"));
        sut = new MergeRequestService(repository, properties, eventPublisher);
    }

    @Test
    void shouldPublishEventWhenMergeRequestIsOpened() {
        // Given
        MergeRequestStatusChange change = new MergeRequestStatusChange(
                PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL, OPEN);
        when(repository.insertOpened(PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL))
                .thenReturn(1);

        // When
        sut.applyStatusChange(change);

        // Then
        verify(eventPublisher, times(1)).publishEvent(new MergeRequestStatusChangedEvent());
    }

    @Test
    void shouldPublishEventWhenMergeRequestIsClosed() {
        // Given
        MergeRequestStatusChange change = new MergeRequestStatusChange(
                PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, null, null, CLOSE);
        when(repository.closeOpened(PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL)).thenReturn(1);

        // When
        sut.applyStatusChange(change);

        // Then
        verify(eventPublisher, times(1)).publishEvent(new MergeRequestStatusChangedEvent());
    }

    @Test
    void shouldNotPublishEventWhenOpeningAnExistingMergeRequest() {
        // Given
        MergeRequestStatusChange change = new MergeRequestStatusChange(
                PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL, OPEN);
        when(repository.insertOpened(PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL))
                .thenReturn(0);

        // When
        sut.applyStatusChange(change);

        // Then
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldNotPublishEventWhenMergeRequestIsAlreadyClosed() {
        // Given
        MergeRequestStatusChange change = new MergeRequestStatusChange(
                PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, null, null, CLOSE);
        when(repository.closeOpened(PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL)).thenReturn(0);

        // When
        sut.applyStatusChange(change);

        // Then
        verifyNoInteractions(eventPublisher);
    }

    @ParameterizedTest
    @EnumSource(value = GitLabMergeRequestStatus.class, names = {"OPEN", "CLOSE"}, mode = EnumSource.Mode.EXCLUDE)
    void shouldRejectUnsupportedAction(GitLabMergeRequestStatus status) {
        // Given
        MergeRequestStatusChange change = new MergeRequestStatusChange(
                PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, null, null, status);

        // When / Then
        assertThatThrownBy(
                () -> sut.applyStatusChange(change)
        ).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(repository, eventPublisher);
    }

    @Test
    void shouldThrowExceptionWithoutPublishingEventWhenMergeRequestCannotBeSaved() {
        // Given
        MergeRequestStatusChange change = new MergeRequestStatusChange(
                PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL, OPEN);
        DataAccessResourceFailureException databaseException = new DataAccessResourceFailureException("Database unavailable");

        when(repository.insertOpened(PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL))
                .thenThrow(databaseException);

        // When / Then
        assertThatThrownBy(
                () -> sut.applyStatusChange(change)
        ).isSameAs(databaseException);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldReturnClosedMergeRequestsInRepositoryOrder() {
        // Given
        PageRequest firstPage = PageRequest.of(0, 2);
        MergeRequestId boardRequestId = new MergeRequestId(PROJECT_ID, MERGE_REQUEST_ID);
        MergeRequestId apiRequestId = new MergeRequestId(OTHER_PROJECT_ID, 41L);
        String apiTitle = "Update API";
        String apiUrl = "https://gitlab.example.com/team/api/-/merge_requests/41";
        MergeRequest boardRequest = closedMergeRequest(boardRequestId, TITLE, URL);
        boardRequest.setAuthorName(AUTHOR_NAME);
        boardRequest.setAuthorAvatarUrl(AUTHOR_AVATAR_URL);
        List<MergeRequest> closedRequests = List.of(
                boardRequest,
                closedMergeRequest(apiRequestId, apiTitle, apiUrl));
        when(repository.findByProjectsAndStatus(Set.of(PROJECT_ID, OTHER_PROJECT_ID), CLOSE, firstPage))
                .thenReturn(new SliceImpl<>(closedRequests, firstPage, false));

        // When
        MergeRequestPageResponse response = sut.getMergeRequests(CLOSE, firstPage);

        // Then
        assertThat(response.mergeRequests()).containsExactly(
                new MergeRequestResponse(PROJECT_ID, MERGE_REQUEST_ID, TITLE, URL, AUTHOR_NAME, AUTHOR_AVATAR_URL, CLOSE),
                new MergeRequestResponse(OTHER_PROJECT_ID, 41L, apiTitle, apiUrl, AUTHOR_NAME, AUTHOR_AVATAR_URL, CLOSE));
    }

    @ParameterizedTest(name = "More pages available: {0}")
    @ValueSource(booleans = {true, false})
    void shouldReportWhetherMorePagesAreAvailable(boolean morePagesAvailable) {
        // Given
        PageRequest firstPage = PageRequest.of(0, 1);
        MergeRequestId requestId = new MergeRequestId(PROJECT_ID, MERGE_REQUEST_ID);
        MergeRequest closedRequest = closedMergeRequest(requestId, TITLE, URL);
        when(repository.findByProjectsAndStatus(Set.of(PROJECT_ID, OTHER_PROJECT_ID), CLOSE, firstPage))
                .thenReturn(new SliceImpl<>(List.of(closedRequest), firstPage, morePagesAvailable));

        // When
        MergeRequestPageResponse response = sut.getMergeRequests(CLOSE, firstPage);

        // Then
        assertThat(response.hasNextPage()).isEqualTo(morePagesAvailable);
    }

    @Test
    void shouldReturnEmptyPageWhenNoRequestsMatch() {
        // Given
        PageRequest page = PageRequest.of(0, 10);
        when(repository.findByProjectsAndStatus(Set.of(PROJECT_ID, OTHER_PROJECT_ID), OPEN, page))
                .thenReturn(new SliceImpl<>(List.of(), page, false));

        // When
        MergeRequestPageResponse response = sut.getMergeRequests(OPEN, page);

        // Then
        assertThat(response.mergeRequests()).isEmpty();
        assertThat(response.hasNextPage()).isFalse();
    }

    private static MergeRequest closedMergeRequest(MergeRequestId id, String title, String url) {
        MergeRequest mergeRequest = new MergeRequest();
        mergeRequest.setId(id);
        mergeRequest.setTitle(title);
        mergeRequest.setUrl(url);
        mergeRequest.setAuthorName(AUTHOR_NAME);
        mergeRequest.setAuthorAvatarUrl(AUTHOR_AVATAR_URL);
        mergeRequest.setStatus(CLOSE);
        return mergeRequest;
    }
}
