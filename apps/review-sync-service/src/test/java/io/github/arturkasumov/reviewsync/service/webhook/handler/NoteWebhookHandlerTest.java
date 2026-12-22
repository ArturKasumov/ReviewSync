package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.MergeRequestReference;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.NoteAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class NoteWebhookHandlerTest {

    @Mock
    private MergeRequestCommentService comments;

    private NoteWebhookHandler handler;

    @BeforeEach
    void setUp() {
        handler = new NoteWebhookHandler(comments, new MergeRequestCommentMapper());
    }

    @Test
    void shouldIgnoreEditedComments() {
        // Given
        GitLabNoteWebhookPayload event = note("MergeRequest", "update", false, new MergeRequestReference(9042L, 42L));

        // When
        handler.handle(event);

        // Then
        verifyNoInteractions(comments);
    }

    @Test
    void shouldIgnoreSystemNotes() {
        // Given
        GitLabNoteWebhookPayload event = note("MergeRequest", "create", true, new MergeRequestReference(9042L, 42L));

        // When
        handler.handle(event);

        // Then
        verifyNoInteractions(comments);
    }

    @Test
    void shouldIgnoreNotesOnIssues() {
        // Given
        GitLabNoteWebhookPayload event = note("Issue", "create", false, null);

        // When
        handler.handle(event);

        // Then
        verifyNoInteractions(comments);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldRejectMissingOrBlankDiscussionId(String discussionId) {
        // Given
        GitLabNoteWebhookPayload event = note(
                "MergeRequest", "create", false, new MergeRequestReference(9042L, 42L), discussionId
        );

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            // When
            var violations = factory.getValidator().validate(event);

            // Then
            assertThat(violations)
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .containsExactly("objectAttributes.discussionId");
        }
    }

    @Test
    void shouldRejectNewMergeRequestCommentWithoutMergeRequest() {
        // Given
        GitLabNoteWebhookPayload event = note("MergeRequest", "create", false, null);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            // When
            Set<ConstraintViolation<GitLabNoteWebhookPayload>> violations = factory.getValidator().validate(event);

            // Then
            assertThat(violations)
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .containsExactly("mergeRequest");
        }
    }

    @Test
    void shouldCreateCommentWhenNewMergeRequestNoteIsSupported() {
        // Given
        GitLabNoteWebhookPayload event = note("MergeRequest", "create", false, new MergeRequestReference(9042L, 42L));

        // When
        handler.handle(event);

        // Then
        ArgumentCaptor<CreateMergeRequestCommentData> captor = ArgumentCaptor.forClass(CreateMergeRequestCommentData.class);
        verify(comments).createMergeRequestComment(captor.capture());
        assertThat(captor.getValue().id()).isEqualTo(1L);
        assertThat(captor.getValue().mergeRequest().id()).isEqualTo(9042L);
        assertThat(captor.getValue().mergeRequest().projectId()).isEqualTo(123L);
        assertThat(captor.getValue().mergeRequest().mergeRequestNumber()).isEqualTo(42L);
        assertThat(captor.getValue().author().name()).isEqualTo("Reviewer");
        assertThat(captor.getValue().diff().text()).isNull();
    }

    private GitLabNoteWebhookPayload note(String type, String action, boolean system, MergeRequestReference reference) {
        return note(type, action, system, reference, "discussion-123");
    }

    private GitLabNoteWebhookPayload note(String type,
                                          String action,
                                          boolean system,
                                          MergeRequestReference reference,
                                          String discussionId) {
        return new GitLabNoteWebhookPayload(
                "note",
                new GitLabProject(123L, "ReviewSync", "https://gitlab.example.com/team/review-sync"),
                new GitLabUser(2L, "Reviewer", null),
                new NoteAttributes(
                        1L,
                        type,
                        action,
                        "Fix validation",
                        2L,
                        discussionId,
                        Instant.EPOCH,
                        system,
                        null,
                        null,
                        null,
                        null
                ),
                reference
        );
    }
}
