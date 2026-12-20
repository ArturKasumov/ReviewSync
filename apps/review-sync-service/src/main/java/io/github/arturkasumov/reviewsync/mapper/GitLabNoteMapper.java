package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.Diff;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.NoteAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabNoteWebhookPayload.Position;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GitLabNoteMapper {

    private static final Pattern LINE_CODE = Pattern.compile(".*_(\\d{1,9})_(\\d{1,9})$");

    public MergeRequestComment toMergeRequestComment(GitLabNoteWebhookPayload payload) {
        NoteAttributes note = payload.objectAttributes();
        Position position = note.position() != null ? note.position() : note.originalPosition();
        Diff diff = note.diff();
        LineNumbers lineNumbers = resolveLineNumbers(position, note.lineCode());

        return new MergeRequestComment(
                note.id(),
                new MergeRequestId(payload.project().projectId(), payload.mergeRequest().mergeRequestId()),
                note.discussionId(),
                note.authorId(),
                payload.user().name(),
                note.body(),
                note.createdAt(),
                resolveFilePath(position, diff, lineNumbers),
                lineNumbers.oldLine(),
                lineNumbers.newLine(),
                diff == null ? null : diff.diff()
        );
    }

    private LineNumbers resolveLineNumbers(Position position, String lineCode) {
        if (position != null && (position.oldLine() != null || position.newLine() != null)) {
            return new LineNumbers(position.oldLine(), position.newLine());
        }
        if (lineCode != null) {
            Matcher matcher = LINE_CODE.matcher(lineCode);
            if (matcher.matches()) {
                return new LineNumbers(parsePositiveLine(matcher.group(1)), parsePositiveLine(matcher.group(2)));
            }
        }
        return new LineNumbers(null, null);
    }

    private Integer parsePositiveLine(String value) {
        int line = Integer.parseInt(value);
        return line > 0 ? line : null;
    }

    private String resolveFilePath(Position position, Diff diff, LineNumbers lineNumbers) {
        String path = position == null ? null : selectFilePath(position.oldPath(), position.newPath(), lineNumbers);
        if (path == null && diff != null) {
            return selectFilePath(diff.oldPath(), diff.newPath(), lineNumbers);
        }
        return path;
    }

    private String selectFilePath(String oldPath, String newPath, LineNumbers lineNumbers) {
        if (lineNumbers.oldLine() != null && lineNumbers.newLine() == null && oldPath != null) {
            return oldPath;
        }
        return newPath != null ? newPath : oldPath;
    }

    private record LineNumbers(
            Integer oldLine,
            Integer newLine
    ) {
    }
}
