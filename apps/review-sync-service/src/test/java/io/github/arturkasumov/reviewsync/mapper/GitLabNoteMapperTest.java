package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.Diff;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.MergeRequestReference;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.NoteAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.Position;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class GitLabNoteMapperTest {

    private final GitLabNoteMapper mapper = new GitLabNoteMapper();

    @Test
    void shouldPreserveDiffAndPositionFromWebhook() {
        // Given
        var event = new GitLabNoteWebhookPayload(
                "note",
                new GitLabProject(123L),
                new GitLabUser("Reviewer", null),
                new NoteAttributes(
                        1L,
                        "MergeRequest",
                        "create",
                        "Fix validation",
                        2L,
                        "thread",
                        Instant.EPOCH,
                        false,
                        null,
                        new Position("Old.java", "New.java", null, 15),
                        null,
                        new Diff("Old.java", "New.java", "@@ -14,1 +14,2 @@\n context\n+added")
                ),
                new MergeRequestReference(42L)
        );

        // When
        var saved = mapper.toMergeRequestComment(event);

        // Then
        assertThat(saved.getFilePath()).isEqualTo("New.java");
        assertThat(saved.getOldLine()).isNull();
        assertThat(saved.getNewLine()).isEqualTo(15);
        assertThat(saved.getDiff()).contains("+added");
    }

    @Test
    void shouldUseLegacyLineCodeForDeletedLine() {
        // Given
        var event = new GitLabNoteWebhookPayload(
                "note",
                new GitLabProject(123L),
                new GitLabUser("Reviewer", null),
                new NoteAttributes(
                        1L,
                        "MergeRequest",
                        "create",
                        "Fix validation",
                        2L,
                        "thread",
                        Instant.EPOCH,
                        false,
                        "hash_9_0",
                        null,
                        null,
                        new Diff("Old.java", "New.java", "-deleted")
                ),
                new MergeRequestReference(42L)
        );

        // When
        var saved = mapper.toMergeRequestComment(event);

        // Then
        assertThat(saved.getFilePath()).isEqualTo("Old.java");
        assertThat(saved.getOldLine()).isEqualTo(9);
        assertThat(saved.getNewLine()).isNull();
    }

    @Test
    void shouldPreserveOriginalPositionWhenCurrentPositionIsMissing() {
        // Given
        var event = new GitLabNoteWebhookPayload(
                "note",
                new GitLabProject(123L),
                new GitLabUser("Reviewer", null),
                new NoteAttributes(
                        1L,
                        "MergeRequest",
                        "create",
                        "Check this line",
                        2L,
                        "thread",
                        Instant.EPOCH,
                        false,
                        null,
                        null,
                        new Position("Filter.java", "Filter.java", 12, 13),
                        null
                ),
                new MergeRequestReference(42L)
        );

        // When
        var comment = mapper.toMergeRequestComment(event);

        // Then
        assertThat(comment.getFilePath()).isEqualTo("Filter.java");
        assertThat(comment.getOldLine()).isEqualTo(12);
        assertThat(comment.getNewLine()).isEqualTo(13);
        assertThat(comment.getDiff()).isNull();
    }
}
