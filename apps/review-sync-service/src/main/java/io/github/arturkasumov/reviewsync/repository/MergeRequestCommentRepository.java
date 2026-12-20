package io.github.arturkasumov.reviewsync.repository;

import io.github.arturkasumov.reviewsync.domain.MergeRequestComment;
import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MergeRequestCommentRepository extends JpaRepository<MergeRequestComment, Long> {

    List<MergeRequestComment> findByMergeRequestIdOrderByCreatedAtAscNoteIdAsc(MergeRequestId mergeRequestId);

    @Modifying
    @Query(
            value = """
                    INSERT INTO merge_request_comment
                        (note_id, project_id, merge_request_id, discussion_id, author_id, author_name, body, created_at,
                         file_path, old_line, new_line, diff)
                    VALUES (:#{#comment.noteId}, :#{#comment.mergeRequestId.projectId},
                            :#{#comment.mergeRequestId.mergeRequestId}, :#{#comment.discussionId},
                            :#{#comment.authorId}, :#{#comment.authorName}, :#{#comment.body}, :#{#comment.createdAt},
                            :#{#comment.filePath}, :#{#comment.oldLine}, :#{#comment.newLine}, :#{#comment.diff})
                    ON CONFLICT (note_id) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertComment(@Param("comment") MergeRequestComment comment);
}
