package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.MergeRequestReference;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.NoteAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class NoteWebhookHandlerTest {

    private static final String MERGE_REQUEST_NOTE_TYPE = "MergeRequest";
    private static final String ISSUE_NOTE_TYPE = "Issue";
    private static final String CREATE_ACTION = "create";
    private static final String UPDATE_ACTION = "update";
    private static final MergeRequestReference MERGE_REQUEST_REFERENCE = new MergeRequestReference(9042L, 42L);

    @Mock
    private MergeRequestCommentService mergeRequestCommentService;

    private NoteWebhookHandler sut;

    @BeforeEach
    void setUp() {
        sut = new NoteWebhookHandler(mergeRequestCommentService, new MergeRequestCommentMapper());
    }

    @Test
    void shouldIgnoreEditedComments() {
        // Given
        GitLabNoteWebhookPayload event = createNote(MERGE_REQUEST_NOTE_TYPE, UPDATE_ACTION, false, MERGE_REQUEST_REFERENCE);

        // When
        sut.handle(event);

        // Then
        verifyNoInteractions(mergeRequestCommentService);
    }

    @Test
    void shouldIgnoreSystemNotes() {
        // Given
        GitLabNoteWebhookPayload event = createNote(MERGE_REQUEST_NOTE_TYPE, CREATE_ACTION, true, MERGE_REQUEST_REFERENCE);

        // When
        sut.handle(event);

        // Then
        verifyNoInteractions(mergeRequestCommentService);
    }

    @Test
    void shouldIgnoreNotesOnIssues() {
        // Given
        GitLabNoteWebhookPayload event = createNote(ISSUE_NOTE_TYPE, CREATE_ACTION, false, null);

        // When
        sut.handle(event);

        // Then
        verifyNoInteractions(mergeRequestCommentService);
    }

    @Test
    void shouldCreateCommentWhenNewMergeRequestNoteIsSupported() {
        // Given
        GitLabNoteWebhookPayload event = createNote(MERGE_REQUEST_NOTE_TYPE, CREATE_ACTION, false, MERGE_REQUEST_REFERENCE);

        // When
        sut.handle(event);

        // Then
        verify(mergeRequestCommentService).createMergeRequestComment(any(CreateMergeRequestCommentData.class));
    }

    private GitLabNoteWebhookPayload createNote(String type,
                                                String action,
                                                boolean system,
                                                MergeRequestReference mergeRequestReference) {
        return new GitLabNoteWebhookPayload(
                GitLabWebhookObjectKind.NOTE.getValue(),
                new GitLabProject(123L, "ReviewSync", "https://gitlab.example.com/team/review-sync"),
                new GitLabUser(2L, "Reviewer", null),
                new NoteAttributes(
                        1L,
                        type,
                        action,
                        "Fix validation",
                        2L,
                        "discussion-123",
                        Instant.EPOCH,
                        system,
                        null,
                        null,
                        null,
                        null
                ),
                mergeRequestReference
        );
    }
}
