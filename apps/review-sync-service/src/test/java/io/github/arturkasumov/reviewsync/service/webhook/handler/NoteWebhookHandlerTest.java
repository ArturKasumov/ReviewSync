package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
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
        GitLabNoteWebhookPayload event = note("MergeRequest", "update", false, new MergeRequestReference(42L));

        // When
        handler.handle(event);

        // Then
        verifyNoInteractions(comments);
    }

    @Test
    void shouldIgnoreSystemNotes() {
        // Given
        GitLabNoteWebhookPayload event = note("MergeRequest", "create", true, new MergeRequestReference(42L));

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
        GitLabNoteWebhookPayload event = note("MergeRequest", "create", false, new MergeRequestReference(42L));

        // When
        handler.handle(event);

        // Then
        ArgumentCaptor<MergeRequestComment> captor = ArgumentCaptor.forClass(MergeRequestComment.class);
        verify(comments).createMergeRequestComment(captor.capture());
        assertThat(captor.getValue().getNoteId()).isEqualTo(1L);
        assertThat(captor.getValue().getMergeRequestId()).isEqualTo(new MergeRequestId(123L, 42L));
        assertThat(captor.getValue().getAuthorName()).isEqualTo("Reviewer");
        assertThat(captor.getValue().getDiff()).isNull();
    }

    private GitLabNoteWebhookPayload note(String type, String action, boolean system, MergeRequestReference reference) {
        return new GitLabNoteWebhookPayload(
                "note",
                new GitLabProject(123L),
                new GitLabUser("Reviewer", null),
                new NoteAttributes(
                        1L,
                        type,
                        action,
                        "Fix validation",
                        2L,
                        null,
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
