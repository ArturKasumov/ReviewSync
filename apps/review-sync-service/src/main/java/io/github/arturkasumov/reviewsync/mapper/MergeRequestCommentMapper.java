package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestCommentEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestDiscussionEntity;
import io.github.arturkasumov.reviewsync.dto.UserData;
import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import org.springframework.stereotype.Component;

@Component
public class MergeRequestCommentMapper {

    public CreateMergeRequestCommentData toCreateMergeRequestCommentData(GitLabNoteWebhookPayload payload) {
        GitLabNoteWebhookPayload.NoteAttributes note = payload.objectAttributes();
        GitLabNoteWebhookPayload.Position position = note.position() != null
                ? note.position()
                : note.originalPosition();
        GitLabNoteWebhookPayload.Diff diff = note.diff();

        return new CreateMergeRequestCommentData(
                note.id(),
                note.discussionId(),
                note.body(),
                note.createdAt(),
                new CreateMergeRequestCommentData.MergeRequestData(
                        payload.mergeRequest().id(),
                        payload.project().projectId(),
                        payload.mergeRequest().mergeRequestNumber()
                ),
                new UserData(
                        note.authorId(),
                        payload.user().name(),
                        payload.user().avatarUrl()
                ),
                new CreateMergeRequestCommentData.DiffData(
                        resolveFilePath(position, diff),
                        position != null ? position.oldLine() : null,
                        position != null ? position.newLine() : null,
                        diff != null ? diff.diff() : null
                )
        );
    }

    public MergeRequestCommentEntity toMergeRequestComment(CreateMergeRequestCommentData data,
                                                           MergeRequestDiscussionEntity discussion,
                                                           GitLabUserEntity author) {
        CreateMergeRequestCommentData.DiffData diff = data.diff();
        return new MergeRequestCommentEntity(
                data.id(),
                discussion,
                author,
                data.body(),
                data.createdAt(),
                diff.filePath(),
                diff.oldLine(),
                diff.newLine(),
                diff.text(),
                true
        );
    }

    public MergeRequestCommentResponse toMergeRequestCommentResponse(MergeRequestCommentEntity comment) {
        return new MergeRequestCommentResponse(
                comment.getId(),
                comment.getDiscussionId(),
                comment.getAuthorId(),
                comment.getAuthorName(),
                comment.getAuthorAvatarUrl(),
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
