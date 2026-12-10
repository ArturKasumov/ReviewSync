package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.MergeRequestStatusChange;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MergeRequestWebhookHandlerTest {

    private static final long PROJECT_ID = 1L;
    private static final long MERGE_REQUEST_ID = 12L;

    private static final String TITLE = "Add new feature";
    private static final String URL =
            "https://gitlab.example.com/team/project/-/merge_requests/12";
    private static final String AUTHOR_NAME = "John Doe";
    private static final String AUTHOR_AVATAR_URL =
            "https://gitlab.example.com/uploads/avatar.png";

    @Mock
    private MergeRequestService mergeRequests;

    @Mock
    private GitLabMergeRequestAttributes attributes;

    @Mock
    private GitLabUser user;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private GitLabWebhookPayload payload;

    @InjectMocks
    private MergeRequestWebhookHandler sut;

    @Test
    void shouldReturnMergeRequestObjectKind() {
        // When
        String objectKind = sut.objectKind();

        // Then
        assertThat(objectKind).isEqualTo(GitLabWebhookObjectKind.MERGE_REQUEST.getValue());
    }

    @Nested
    class Handle {

        @ParameterizedTest
        @EnumSource(
                value = GitLabMergeRequestStatus.class,
                names = {"OPEN", "CLOSE"}
        )
        void shouldApplyStatusChangeWhenActionIsSupported(GitLabMergeRequestStatus action) {
            // Given
            prepareSupportedPayload(action);

            MergeRequestStatusChange expectedChange =
                    new MergeRequestStatusChange(
                            PROJECT_ID,
                            MERGE_REQUEST_ID,
                            TITLE,
                            URL,
                            AUTHOR_NAME,
                            AUTHOR_AVATAR_URL,
                            action
                    );

            // When
            sut.handle(payload);

            // Then
            verify(mergeRequests).applyStatusChange(expectedChange);
        }

        @ParameterizedTest
        @EnumSource(
                value = GitLabMergeRequestStatus.class,
                names = {"OPEN", "CLOSE"},
                mode = EnumSource.Mode.EXCLUDE
        )
        void shouldIgnoreUnsupportedAction(GitLabMergeRequestStatus action) {
            // Given
            when(payload.objectAttributes()).thenReturn(attributes);
            when(attributes.action()).thenReturn(action);

            // When
            sut.handle(payload);

            // Then
            verifyNoInteractions(mergeRequests);
        }

        @Test
        void shouldPropagateExceptionWhenStatusChangeFails() {
            // Given
            prepareSupportedPayload(GitLabMergeRequestStatus.OPEN);

            Exception exception =
                    new IllegalStateException("Failed to apply status change");

            doThrow(exception)
                    .when(mergeRequests)
                    .applyStatusChange(any(MergeRequestStatusChange.class));

            // When / Then
            assertThatThrownBy(() -> sut.handle(payload))
                    .isSameAs(exception);
        }
    }

    private void prepareSupportedPayload(GitLabMergeRequestStatus action) {
        when(payload.objectAttributes()).thenReturn(attributes);
        when(payload.project().projectId()).thenReturn(PROJECT_ID);
        when(payload.user()).thenReturn(user);

        when(attributes.action()).thenReturn(action);
        when(attributes.mergeRequestId()).thenReturn(MERGE_REQUEST_ID);
        when(attributes.title()).thenReturn(TITLE);
        when(attributes.url()).thenReturn(URL);

        when(user.name()).thenReturn(AUTHOR_NAME);
        when(user.avatarUrl()).thenReturn(AUTHOR_AVATAR_URL);
    }
}