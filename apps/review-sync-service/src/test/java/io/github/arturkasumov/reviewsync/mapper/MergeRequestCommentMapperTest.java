package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.Diff;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.Position;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class MergeRequestCommentMapperTest {

    private final MergeRequestCommentMapper mapper = new MergeRequestCommentMapper();

    @Test
    void shouldMapCommentOnAddedLine() {
        // Given
        Position position = new Position(
                "src/main/java/service/UserService.java",
                "src/main/java/service/UserValidationService.java",
                null,
                42
        );

        Diff diff = new Diff(
                "src/main/java/service/UserService.java",
                "src/main/java/service/UserValidationService.java",
                "@@ -41,1 +41,2 @@\n public void validate(User user) {\n+    Objects.requireNonNull(user);"
        );

        GitLabNoteWebhookPayload payload = new GitLabNoteWebhookPayload(
                GitLabWebhookObjectKind.NOTE.getValue(),
                new GitLabProject(10L),
                new GitLabUser("John Smith", null),
                new GitLabNoteWebhookPayload.NoteAttributes(
                        50L,
                        "MergeRequest",
                        "create",
                        "Please add a unit test for this validation.",
                        327L,
                        "c3d97fd471f210a5dc8b97a409e3bea95ee06c14",
                        Instant.parse("2026-12-18T14:32:15Z"),
                        false,
                        null,
                        position,
                        null,
                        diff
                ),
                new GitLabNoteWebhookPayload.MergeRequestReference(87L)
        );

        // When
        MergeRequestComment comment = mapper.toMergeRequestComment(payload);

        // Then
        assertThat(comment.getNoteId()).isEqualTo(50L);
        assertThat(comment.getMergeRequestId()).isEqualTo(new MergeRequestId(10L, 87L));
        assertThat(comment.getDiscussionId()).isEqualTo("c3d97fd471f210a5dc8b97a409e3bea95ee06c14");
        assertThat(comment.getAuthorId()).isEqualTo(327L);
        assertThat(comment.getAuthorName()).isEqualTo("John Smith");
        assertThat(comment.getBody()).isEqualTo("Please add a unit test for this validation.");
        assertThat(comment.getCreatedAt()).isEqualTo(Instant.parse("2026-12-18T14:32:15Z"));
        assertThat(comment.getFilePath()).isEqualTo("src/main/java/service/UserValidationService.java");
        assertThat(comment.getOldLine()).isNull();
        assertThat(comment.getNewLine()).isEqualTo(42);
        assertThat(comment.getDiff()).isEqualTo(diff.diff());
    }

    @Test
    void shouldMapMergeRequestCommentToResponse() {
        // Given
        MergeRequestComment comment = new MergeRequestComment(
                84521L,
                new MergeRequestId(1542L, 87L),
                "c3d97fd471f210a5dc8b97a409e3bea95ee06c14",
                327L,
                "John Smith",
                "Please add a unit test for this validation.",
                Instant.parse("2026-12-18T14:32:15Z"),
                "src/main/java/service/UserService.java",
                35,
                38,
                "@@ -35,1 +38,1 @@\n     Objects.requireNonNull(user);"
        );

        // When
        MergeRequestCommentResponse response = mapper.toMergeRequestCommentResponse(comment);

        // Then
        assertThat(response.noteId()).isEqualTo(comment.getNoteId());
        assertThat(response.discussionId()).isEqualTo(comment.getDiscussionId());
        assertThat(response.authorId()).isEqualTo(comment.getAuthorId());
        assertThat(response.authorName()).isEqualTo(comment.getAuthorName());
        assertThat(response.body()).isEqualTo(comment.getBody());
        assertThat(response.createdAt()).isEqualTo(comment.getCreatedAt());
        assertThat(response.filePath()).isEqualTo(comment.getFilePath());
        assertThat(response.oldLine()).isEqualTo(comment.getOldLine());
        assertThat(response.newLine()).isEqualTo(comment.getNewLine());
        assertThat(response.diff()).isEqualTo(comment.getDiff());
    }
}
