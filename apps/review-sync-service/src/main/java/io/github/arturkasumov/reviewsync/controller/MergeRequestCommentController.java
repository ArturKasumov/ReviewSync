package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.domain.MergeRequestId;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/merge-requests")
@RequiredArgsConstructor
public class MergeRequestCommentController {

    private final MergeRequestCommentService mergeRequestCommentService;

    @GetMapping(
            path = "/{projectId}/{mergeRequestId}/comments"
    )
    @ResponseStatus(HttpStatus.OK)
    public List<MergeRequestCommentResponse> getMergeRequestComments(
                                                                     @PathVariable @Positive long projectId,
                                                                     @PathVariable @Positive long mergeRequestId) {
        return mergeRequestCommentService.getMergeRequestComments(new MergeRequestId(projectId, mergeRequestId));
    }
}
