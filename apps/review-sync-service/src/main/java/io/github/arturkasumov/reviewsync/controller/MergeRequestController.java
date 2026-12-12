package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/v1")
@RequiredArgsConstructor
public class MergeRequestController {

    private final MergeRequestService mergeRequestService;

    @GetMapping(
            path = "/merge-requests"
    )
    public MergeRequestPageResponse getMergeRequestService(@RequestParam GitLabMergeRequestStatus status,
                                                           @RequestParam(defaultValue = "0") @PositiveOrZero int page,
                                                           @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        return mergeRequestService.getMergeRequests(status, PageRequest.of(page, size));
    }
}
