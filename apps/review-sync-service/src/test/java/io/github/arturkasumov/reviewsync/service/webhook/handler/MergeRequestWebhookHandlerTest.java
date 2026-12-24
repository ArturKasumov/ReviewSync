package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.OpenMergeRequestData;
import io.github.arturkasumov.reviewsync.dto.ProjectData;
import io.github.arturkasumov.reviewsync.dto.ReviewerData;
import io.github.arturkasumov.reviewsync.dto.UserData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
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
    private MergeRequestService mergeRequestService;

    @Mock
    private GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes attributes;

    @Mock
    private GitLabUser user;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private GitLabMergeRequestWebhookPayload payload;

    private MergeRequestWebhookHandler sut;

    @BeforeEach
    void setUp() {
        sut = new MergeRequestWebhookHandler(mergeRequestService, new MergeRequestMapper());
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
        void shouldHandleCloseMergeRequest() {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(GitLabMergeRequestStatus.CLOSE);
            when(attributes.id()).thenReturn(9012L);

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequestService).closeMergeRequest(9012L);
            verifyNoMoreInteractions(mergeRequestService);
        }

        @Test
        void shouldHandleMergeMergeRequest() {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(GitLabMergeRequestStatus.MERGE);
            when(attributes.id()).thenReturn(9012L);

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequestService).mergeMergeRequest(9012L);
            verifyNoMoreInteractions(mergeRequestService);
        }

        @Test
        void shouldHandleOpenMergeRequest() {
            // Given
            prepareOpenGitLabMergeRequestWebhookPayload();

            OpenMergeRequestData expectedData = new OpenMergeRequestData(
                    9012L,
                    MERGE_REQUEST_NUMBER,
                    TITLE,
                    URL,
                    new ProjectData(PROJECT_ID, "Demo", URL),
                    new UserData(55L, AUTHOR_NAME, AUTHOR_AVATAR_URL),
                    List.of()
            );

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequestService).openMergeRequest(expectedData);
        }

        @ParameterizedTest
        @EnumSource(names = {"APPROVAL", "APPROVED", "UNAPPROVAL", "UNAPPROVED"})
        void shouldSynchronizeReviewers(GitLabMergeRequestStatus action) {
            // Given
            var event = new GitLabMergeRequestWebhookPayload(
                    GitLabWebhookObjectKind.MERGE_REQUEST.getValue(),
                    new GitLabProject(PROJECT_ID, "Demo", URL),
                    new GitLabUser(55L, AUTHOR_NAME, AUTHOR_AVATAR_URL),
                    List.of(new GitLabMergeRequestWebhookPayload.Reviewer(77L, "Leo", null, ReviewerState.REVIEW_STARTED)),
                    new GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes(
                            action,
                            9012L,
                            MERGE_REQUEST_NUMBER,
                            TITLE,
                            URL
                    )
            );

            // When
            sut.handle(event);

            // Then
            var reviewer = new ReviewerData(new UserData(77L, "Leo", null), ReviewerState.REVIEW_STARTED);
            verify(mergeRequestService).updateReviewers(9012L, List.of(reviewer));
            verifyNoMoreInteractions(mergeRequestService);
        }

        @ParameterizedTest
        @EnumSource(names = {"REOPEN", "UPDATE", "UNKNOWN"})
        void shouldIgnoreUnsupportedActions(GitLabMergeRequestStatus action) {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(action);

            // When
            sut.handle(payload);

            // Then
            verifyNoInteractions(mergeRequestService);
        }

        @Test
        void shouldPropagateExceptionWhenOpenMergeRequestFails() {
            // Given
            prepareOpenGitLabMergeRequestWebhookPayload();

            Exception exception = new IllegalStateException("Unexpected error");

            doThrow(exception)
                    .when(mergeRequestService)
                    .openMergeRequest(any(OpenMergeRequestData.class));

            // When / Then
            assertThatThrownBy(() -> sut.handle(payload))
                    .isSameAs(exception);
        }
    }

    private void prepareOpenGitLabMergeRequestWebhookPayload() {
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
