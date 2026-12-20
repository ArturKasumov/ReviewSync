package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.mapper.GitLabNoteMapper;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NoteWebhookHandler implements GitLabWebhookHandler {

    private final MergeRequestCommentService mergeRequestCommentService;
    private final GitLabNoteMapper gitLabNoteMapper;

    @Override
    public String objectKind() {
        return GitLabWebhookObjectKind.NOTE.getValue();
    }

    @Override
    public void handle(GitLabWebhookPayload event) {
        GitLabNoteWebhookPayload payload = (GitLabNoteWebhookPayload) event;
        if (!isNewMergeRequestComment(payload.objectAttributes())) {
            return;
        }
        if (payload.mergeRequest() == null) {
            throw new InvalidGitLabWebhookException();
        }

        mergeRequestCommentService.createComment(gitLabNoteMapper.toMergeRequestComment(payload));
    }

    private boolean isNewMergeRequestComment(GitLabNoteWebhookPayload.NoteAttributes note) {
        return "MergeRequest".equals(note.noteableType())
                && "create".equals(note.action())
                && !Boolean.TRUE.equals(note.system());
    }
}
