package io.github.arturkasumov.reviewsync.service.webhook.handler;

import io.github.arturkasumov.reviewsync.dto.CreateMergeRequestCommentData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.NoteAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.mapper.MergeRequestCommentMapper;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NoteWebhookHandler implements GitLabWebhookHandler {

    private static final String MERGE_REQUEST_NOTEABLE_TYPE = "MergeRequest";
    private static final String CREATE_ACTION = "create";

    private final MergeRequestCommentService mergeRequestCommentService;
    private final MergeRequestCommentMapper mergeRequestCommentMapper;

    @Override
    public String objectKind() {
        return GitLabWebhookObjectKind.NOTE.getValue();
    }

    @Override
    public void handle(GitLabWebhookPayload event) {
        GitLabNoteWebhookPayload payload = (GitLabNoteWebhookPayload) event;

        if (!isSupportedComment(payload.objectAttributes())) {
            log.warn("Unsupported GitLab comment received");
            return;
        }

        CreateMergeRequestCommentData data = mergeRequestCommentMapper.toCreateMergeRequestCommentData(payload);
        mergeRequestCommentService.createMergeRequestComment(data);
    }

    private boolean isSupportedComment(NoteAttributes note) {
        return isMergeRequestComment(note)
                && isCreateAction(note)
                && !isSystemNote(note);
    }

    private boolean isMergeRequestComment(NoteAttributes note) {
        return MERGE_REQUEST_NOTEABLE_TYPE.equals(note.noteableType());
    }

    private boolean isCreateAction(NoteAttributes note) {
        return CREATE_ACTION.equals(note.action());
    }

    private boolean isSystemNote(NoteAttributes note) {
        return Boolean.TRUE.equals(note.system());
    }
}
