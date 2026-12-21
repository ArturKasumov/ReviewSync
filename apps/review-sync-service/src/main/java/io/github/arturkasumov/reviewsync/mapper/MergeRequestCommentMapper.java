package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import org.springframework.stereotype.Component;

@Component
public class MergeRequestCommentMapper {

    public MergeRequestComment toMergeRequestComment(GitLabNoteWebhookPayload payload) {
        GitLabNoteWebhookPayload.NoteAttributes note = payload.objectAttributes();
        GitLabNoteWebhookPayload.Position position = note.position() != null
                ? note.position()
                : note.originalPosition();
        GitLabNoteWebhookPayload.Diff diff = note.diff();

        return new MergeRequestComment(
                note.id(),
                new MergeRequestId(
                        payload.project().projectId(),
                        payload.mergeRequest().mergeRequestId()
                ),
                note.discussionId(),
                note.authorId(),
                payload.user().name(),
                note.body(),
                note.createdAt(),
                resolveFilePath(position, diff),
                position != null ? position.oldLine() : null,
                position != null ? position.newLine() : null,
                diff != null ? diff.diff() : null
        );
    }

    public MergeRequestCommentResponse toMergeRequestCommentResponse(MergeRequestComment comment) {
        return new MergeRequestCommentResponse(
                comment.getNoteId(),
                comment.getDiscussionId(),
                comment.getAuthorId(),
                comment.getAuthorName(),
                comment.getBody(),
                comment.getCreatedAt(),
                comment.getFilePath(),
                comment.getOldLine(),
                comment.getNewLine(),
                comment.getDiff()
        );
    }

    private String resolveFilePath(GitLabNoteWebhookPayload.Position position, GitLabNoteWebhookPayload.Diff diff) {
        if (position == null) {
            return diff != null ? diff.newPath() : null;
        }

        if (position.oldLine() != null && position.newLine() == null) {
            return position.oldPath();
        }

        return position.newPath();
    }
}
