package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.ReviewerData;
import io.github.arturkasumov.reviewsync.dto.UserData;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import io.github.arturkasumov.reviewsync.dto.OpenMergeRequestData;
import io.github.arturkasumov.reviewsync.dto.ProjectData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestMapper;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MergeRequestWebhookHandlerTest {

    private static final long PROJECT_ID = 1L;
    private static final long MERGE_REQUEST_NUMBER = 12L;

    private static final String TITLE = "Add new feature";
    private static final String URL = "https://gitlab.example.com/team/project/-/merge_requests/12";
    private static final String AUTHOR_NAME = "John Doe";
    private static final String AUTHOR_AVATAR_URL = "https://gitlab.example.com/uploads/avatar.png";

    @Mock
    private MergeRequestService mergeRequests;

    @Mock
    private GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes attributes;

    @Mock
    private GitLabUser user;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private GitLabMergeRequestWebhookPayload payload;

    private MergeRequestWebhookHandler sut;

    @BeforeEach
    void setUp() {
        sut = new MergeRequestWebhookHandler(mergeRequests, new MergeRequestMapper());
    }

    @Test
    void shouldReturnMergeRequestObjectKind() {
        // When
        String objectKind = sut.objectKind();

        // Then
        assertThat(objectKind).isEqualTo(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
    }

    @Nested
    class Handle {

        @Test
        void shouldCloseMergeRequestUsingOnlyItsId() {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(GitLabMergeRequestStatus.CLOSE);
            when(attributes.id()).thenReturn(9012L);

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequests).closeMergeRequest(9012L);
            verifyNoMoreInteractions(mergeRequests);
        }

        @Test
        void shouldMergeUsingOnlyItsId() {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(GitLabMergeRequestStatus.MERGE);
            when(attributes.id()).thenReturn(9012L);

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequests).mergeMergeRequest(9012L);
            verifyNoMoreInteractions(mergeRequests);
        }

        @ParameterizedTest
        @EnumSource(names = {"UPDATE", "APPROVAL", "APPROVED", "UNAPPROVAL", "UNAPPROVED"})
        void shouldSynchronizeReviewers(GitLabMergeRequestStatus action) {
            // Given
            var event = eventWithReviewer(action);

            // When
            sut.handle(event);

            // Then
            var reviewer = new ReviewerData(new UserData(77L, "Leo", null), ReviewerState.REVIEW_STARTED);
            verify(mergeRequests).updateReviewers(PROJECT_ID, 9012L, List.of(reviewer));
            verifyNoMoreInteractions(mergeRequests);
        }

        @Test
        void shouldIgnoreReopenEvenWithReviewers() {
            // Given
            var event = eventWithReviewer(GitLabMergeRequestStatus.REOPEN);

            // When
            sut.handle(event);

            // Then
            verifyNoInteractions(mergeRequests);
        }

        private GitLabMergeRequestWebhookPayload eventWithReviewer(GitLabMergeRequestStatus action) {
            var project = new GitLabProject(PROJECT_ID, "Demo", URL);
            var attributes = new GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes(
                    action,
                    9012L,
                    MERGE_REQUEST_NUMBER,
                    TITLE,
                    URL
            );
            var reviewer = new GitLabMergeRequestWebhookPayload.Reviewer(77L, "Leo", null, ReviewerState.REVIEW_STARTED);
            return new GitLabMergeRequestWebhookPayload("merge_request", project, user, List.of(reviewer), attributes);
        }

        @Test
        void shouldOpenMergeRequestWithWebhookData() {
            // Given
            prepareOpenPayload();
            when(payload.reviewers()).thenReturn(
                    List.of(
                            new GitLabMergeRequestWebhookPayload.Reviewer(77L, "Leo", null, ReviewerState.APPROVED)
                    )
            );

            OpenMergeRequestData expectedData = new OpenMergeRequestData(
                    9012L,
                    MERGE_REQUEST_NUMBER,
                    TITLE,
                    URL,
                    new ProjectData(PROJECT_ID, "Demo", URL),
                    new UserData(55L, AUTHOR_NAME, AUTHOR_AVATAR_URL),
                    List.of(new ReviewerData(new UserData(77L, "Leo", null), ReviewerState.APPROVED))
            );

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequests).openMergeRequest(expectedData);
        }

        @Test
        void shouldClearReviewersWhenReviewersListIsEmpty() {
            // Given
            var project = new GitLabProject(PROJECT_ID, "Demo", URL);
            var update = new GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes(
                    GitLabMergeRequestStatus.UPDATE,
                    9012L,
                    MERGE_REQUEST_NUMBER,
                    TITLE,
                    URL
            );
            var event = new GitLabMergeRequestWebhookPayload("merge_request", project, user, List.of(), update);

            // When
            sut.handle(event);

            // Then
            verify(mergeRequests).updateReviewers(PROJECT_ID, 9012L, List.of());
        }

        @ParameterizedTest
        @EnumSource(
                value = GitLabMergeRequestStatus.class,
                names = {"OPEN", "CLOSE", "MERGE"},
                mode = EnumSource.Mode.EXCLUDE
        )
        void shouldIgnoreActionsWithoutReviewerData(GitLabMergeRequestStatus action) {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(action);
            lenient().when(payload.reviewers()).thenReturn(null);

            // When
            sut.handle(payload);

            // Then
            verifyNoInteractions(mergeRequests);
        }

        @Test
        void shouldPropagateExceptionWhenOpeningFails() {
            // Given
            prepareOpenPayload();

            Exception exception = new IllegalStateException("Failed to apply status change");

            doThrow(exception)
                    .when(mergeRequests)
                    .openMergeRequest(any(OpenMergeRequestData.class));

            // When / Then
            assertThatThrownBy(() -> sut.handle(payload))
                    .isSameAs(exception);
        }
    }

    private void prepareOpenPayload() {
        when(payload.objectAttributes()).thenReturn(attributes);
        when(payload.reviewers()).thenReturn(List.of());
        when(payload.project().projectId()).thenReturn(PROJECT_ID);
        when(payload.project().name()).thenReturn("Demo");
        when(payload.project().url()).thenReturn(URL);
        when(user.id()).thenReturn(55L);
        when(payload.user()).thenReturn(user);

        when(attributes.action()).thenReturn(GitLabMergeRequestStatus.OPEN);
        when(attributes.id()).thenReturn(9012L);
        when(attributes.mergeRequestNumber()).thenReturn(MERGE_REQUEST_NUMBER);
        when(attributes.title()).thenReturn(TITLE);
        when(attributes.url()).thenReturn(URL);

        when(user.name()).thenReturn(AUTHOR_NAME);
        when(user.avatarUrl()).thenReturn(AUTHOR_AVATAR_URL);
    }
}
