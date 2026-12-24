package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.enums.ErrorCode;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MergeRequestController.class)
class MergeRequestControllerTest {

    private static final String URL = "/api/v1/merge-requests";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MergeRequestService mergeRequestService;

    @Test
    void shouldReturnMergeRequestsWithDefaultPagination() throws Exception {
        // Given
        GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;
        PageRequest pageable = PageRequest.of(0, 20);
        MergeRequestPageResponse response = new MergeRequestPageResponse(List.of(), false);

        when(mergeRequestService.getMergeRequests(status, null, null, pageable))
                .thenReturn(response);

        // When
        ResultActions result = mockMvc.perform(
                get(URL)
                        .param("status", status.name())
        );

        // Then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.mergeRequests").isEmpty())
                .andExpect(jsonPath("$.hasNextPage").value(false));

        verify(mergeRequestService).getMergeRequests(status, null, null, pageable);
    }

    @Test
    void shouldReturnMergeRequestsWithCustomPagination() throws Exception {
        // Given
        GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;
        PageRequest pageable = PageRequest.of(2, 50);
        MergeRequestPageResponse response = new MergeRequestPageResponse(List.of(), true);

        when(mergeRequestService.getMergeRequests(status, null, null, pageable))
                .thenReturn(response);

        // When
        ResultActions result = mockMvc.perform(
                get(URL)
                        .param("status", status.name())
                        .param("page", "2")
                        .param("size", "50")
        );

        // Then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.mergeRequests").isEmpty())
                .andExpect(jsonPath("$.hasNextPage").value(true));

        verify(mergeRequestService).getMergeRequests(status, null, null, pageable);
    }

    @ParameterizedTest
    @CsvSource({"authorId, 123", "reviewerId, 123"})
    void shouldPassPersonalFilterToService(String parameter, Long userId) throws Exception {
        // Given
        Long authorId = parameter.equals("authorId") ? userId : null;
        Long reviewerId = parameter.equals("reviewerId") ? userId : null;
        when(
                mergeRequestService
                        .getMergeRequests(GitLabMergeRequestStatus.OPEN, authorId, reviewerId, PageRequest.of(0, 20))
        )
                .thenReturn(new MergeRequestPageResponse(List.of(), false));

        // When
        ResultActions result = mockMvc.perform(get(URL).param("status", "OPEN").param(parameter, userId.toString()));

        // Then
        result.andExpect(status().isOk());
        verify(mergeRequestService)
                .getMergeRequests(GitLabMergeRequestStatus.OPEN, authorId, reviewerId, PageRequest.of(0, 20));
    }

    @ParameterizedTest
    @CsvSource({"authorId, 0", "reviewerId, -1", "reviewerId, abc"})
    void shouldRejectInvalidPersonalFilter(String parameter, String userId) throws Exception {
        // Given
        MockHttpServletRequestBuilder request = get(URL).param("status", "OPEN").param(parameter, userId);

        // When
        ResultActions result = mockMvc.perform(request);

        // Then
        result.andExpect(status().isBadRequest());
        verifyNoInteractions(mergeRequestService);
    }

    @ParameterizedTest
    @CsvSource(
        {
                "-1, 20",
                "0, 0",
                "0, -1",
                "0, 101",
                "abc, 20",
                "0, abc"
        }
    )
    void shouldRejectInvalidPagination(String page,
                                       String size)
            throws Exception {
        // Given
        GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;

        // When
        ResultActions result = mockMvc.perform(
                get(URL)
                        .param("status", status.name())
                        .param("page", page)
                        .param("size", size)
        );

        // Then
        result.andExpect(status().isBadRequest());

        verifyNoInteractions(mergeRequestService);
    }

    @Test
    void shouldRejectRequestWithoutStatus() throws Exception {
        // When
        ResultActions result = mockMvc.perform(get(URL));

        // Then
        result.andExpect(status().isBadRequest());

        verifyNoInteractions(mergeRequestService);
    }

    @Test
    void shouldRejectUnsupportedStatus() throws Exception {
        // Given
        MockHttpServletRequestBuilder request = get(URL)
                .param("status", "MISSING_STATUS");

        // When
        ResultActions result = mockMvc.perform(request);

        // Then
        result.andExpect(status().isBadRequest());

        verifyNoInteractions(mergeRequestService);
    }

    @Test
    void shouldReturnInternalServerErrorWhenServiceFails() throws Exception {
        // Given
        GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;
        PageRequest pageable = PageRequest.of(0, 20);

        when(mergeRequestService.getMergeRequests(status, null, null, pageable))
                .thenThrow(new RuntimeException("Unexpected error"));

        // When
        ResultActions result = mockMvc.perform(
                get(URL)
                        .param("status", status.name())
        );

        // Then
        result.andExpect(status().isInternalServerError())
                .andExpect(
                        jsonPath("$.code")
                                .value(ErrorCode.INTERNAL_ERROR.code())
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(ErrorCode.INTERNAL_ERROR.defaultMessage())
                )
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(mergeRequestService).getMergeRequests(status, null, null, pageable);
    }
}
