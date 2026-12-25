package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.*;
import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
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

    private final MergeRequestCommentMapper sut = new MergeRequestCommentMapper();

    @Test
    void shouldMapToCreateMergeRequestCommentData() {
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
                new GitLabProject(10L, "ReviewSync", "https://gitlab.example.com/team/review-sync"),
                new GitLabUser(327L, "John Smith", null),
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
                new GitLabNoteWebhookPayload.MergeRequestReference(9087L, 87L)
        );

        // When
        CreateMergeRequestCommentData comment = sut.toCreateMergeRequestCommentData(payload);

        // Then
        assertThat(comment.id()).isEqualTo(50L);
        assertThat(comment.mergeRequest().id()).isEqualTo(9087L);
        assertThat(comment.mergeRequest().projectId()).isEqualTo(10L);
        assertThat(comment.mergeRequest().mergeRequestNumber()).isEqualTo(87L);
        assertThat(comment.discussionId()).isEqualTo("c3d97fd471f210a5dc8b97a409e3bea95ee06c14");
        assertThat(comment.author().id()).isEqualTo(327L);
        assertThat(comment.author().name()).isEqualTo("John Smith");
        assertThat(comment.body()).isEqualTo("Please add a unit test for this validation.");
        assertThat(comment.createdAt()).isEqualTo(Instant.parse("2026-12-18T14:32:15Z"));
        assertThat(comment.diff().filePath()).isEqualTo("src/main/java/service/UserValidationService.java");
        assertThat(comment.diff().oldLine()).isNull();
        assertThat(comment.diff().newLine()).isEqualTo(42);
        assertThat(comment.diff().text()).isEqualTo(diff.diff());
    }

    @Test
    void shouldMapMergeRequestCommentToResponse() {
        // Given
        MergeRequestEntity request = new MergeRequestEntity();
        request.setId(9087L);
        request.setProjectId(1542L);
        request.setMergeRequestNumber(87L);
        MergeRequestCommentEntity comment = new MergeRequestCommentEntity(
                84521L,
                new MergeRequestDiscussionEntity(124L, request, "c3d97fd471f210a5dc8b97a409e3bea95ee06c14"),
                new GitLabUserEntity(327L, "John Smith", "https://example.com/avatar.png", true),
                "Please add a unit test for this validation.",
                Instant.parse("2026-12-18T14:32:15Z"),
                "src/main/java/service/UserService.java",
                35,
                38,
                "@@ -35,1 +38,1 @@\n     Objects.requireNonNull(user);",
                false
        );

        // When
        MergeRequestCommentResponse response = sut.toMergeRequestCommentResponse(comment);

        // Then
        assertThat(response.noteId()).isEqualTo(comment.getId());
        assertThat(response.discussionId()).isEqualTo(comment.getDiscussionId());
        assertThat(response.authorId()).isEqualTo(comment.getAuthorId());
        assertThat(response.authorName()).isEqualTo(comment.getAuthorName());
        assertThat(response.authorAvatarUrl()).isEqualTo(comment.getAuthorAvatarUrl());
        assertThat(response.body()).isEqualTo(comment.getBody());
        assertThat(response.createdAt()).isEqualTo(comment.getCreatedAt());
        assertThat(response.filePath()).isEqualTo(comment.getFilePath());
        assertThat(response.oldLine()).isEqualTo(comment.getOldLine());
        assertThat(response.newLine()).isEqualTo(comment.getNewLine());
        assertThat(response.diff()).isEqualTo(comment.getDiff());
    }
}
