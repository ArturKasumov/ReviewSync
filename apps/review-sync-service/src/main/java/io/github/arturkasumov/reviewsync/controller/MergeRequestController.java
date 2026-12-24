package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.MergeRequestSearchCriteria;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/merge-requests")
@RequiredArgsConstructor
public class MergeRequestController {

    private final MergeRequestService mergeRequestService;
    private final MergeRequestCommentService mergeRequestCommentService;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public MergeRequestPageResponse getMergeRequests(@Valid @ModelAttribute MergeRequestSearchCriteria criteria,
                                                     @RequestParam(defaultValue = "0") @PositiveOrZero int page,
                                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        return mergeRequestService.getMergeRequests(criteria, PageRequest.of(page, size));
    }

    @GetMapping(
            path = "/{projectId}/{mergeRequestNumber}/comments"
    )
    @ResponseStatus(HttpStatus.OK)
    public List<MergeRequestCommentResponse> getMergeRequestComments(
                                                                     @PathVariable @Positive long projectId,
                                                                     @PathVariable @Positive long mergeRequestNumber) {
        return mergeRequestCommentService.getMergeRequestComments(projectId, mergeRequestNumber);
    }
}
