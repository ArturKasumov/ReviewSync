package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1")
@RequiredArgsConstructor
public class MergeRequestController {

    private final MergeRequestService mergeRequestService;

    @GetMapping(
            path = "/merge-requests"
    )
    @ResponseStatus(HttpStatus.OK)
    public MergeRequestPageResponse getMergeRequests(@RequestParam GitLabMergeRequestStatus status,
                                                     @RequestParam(defaultValue = "0") @PositiveOrZero int page,
                                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                     @RequestParam(required = false) @Positive Long authorId,
                                                     @RequestParam(required = false) @Positive Long reviewerId) {

        return mergeRequestService.getMergeRequests(status, authorId, reviewerId, PageRequest.of(page, size));
    }
}
