package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.MergeRequestSearchCriteria;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestCommentResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestPageResponse;
import io.github.arturkasumov.reviewsync.enums.ErrorCode;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.service.MergeRequestCommentService;
import io.github.arturkasumov.reviewsync.service.MergeRequestService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(MergeRequestController.class)
@MockitoBean(types = {SecurityFilterChain.class, ClientRegistrationRepository.class})
class MergeRequestControllerTest {

    private static final String URL = "/api/v1/merge-requests";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MergeRequestService mergeRequestService;

    @MockitoBean
    private MergeRequestCommentService mergeRequestCommentService;

    @Nested
    class GetMergeRequests {

        @Test
        void shouldReturnMergeRequestsWithDefaultPagination() throws Exception {
            // Given
            GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;
            PageRequest pageable = PageRequest.of(0, 20);
            MergeRequestPageResponse response = new MergeRequestPageResponse(List.of(), false);

            when(mergeRequestService.getMergeRequests(new MergeRequestSearchCriteria(status, null, null), pageable))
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

            verify(mergeRequestService).getMergeRequests(new MergeRequestSearchCriteria(status, null, null), pageable);
        }

        @Test
        void shouldReturnMergeRequestsWithCustomPagination() throws Exception {
            // Given
            GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;
            PageRequest pageable = PageRequest.of(2, 50);
            MergeRequestPageResponse response = new MergeRequestPageResponse(List.of(), true);

            when(mergeRequestService.getMergeRequests(new MergeRequestSearchCriteria(status, null, null), pageable))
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

            verify(mergeRequestService).getMergeRequests(new MergeRequestSearchCriteria(status, null, null), pageable);
        }

        @Test
        void shouldRejectInvalidReviewerId() throws Exception {
            // Given
            MockHttpServletRequestBuilder request = get(URL)
                    .param("status", "OPEN")
                    .param("reviewerId", "-1");

            // When
            ResultActions result = mockMvc.perform(request);

            // Then
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.code()));

            verifyNoInteractions(mergeRequestService);
        }

        @Test
        void shouldPassFiltersToService() throws Exception {
            // Given
            MergeRequestSearchCriteria criteria = new MergeRequestSearchCriteria(GitLabMergeRequestStatus.OPEN, 123L, 456L);
            PageRequest pageable = PageRequest.of(0, 20);
            when(mergeRequestService.getMergeRequests(criteria, pageable))
                    .thenReturn(new MergeRequestPageResponse(List.of(), false));

            // When
            ResultActions result = mockMvc.perform(
                    get(URL)
                            .param("status", "OPEN")
                            .param("authorId", "123")
                            .param("reviewerId", "456")
            );

            // Then
            result.andExpect(status().isOk());
            verify(mergeRequestService).getMergeRequests(criteria, pageable);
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
        void shouldRejectInvalidPagination(String page, String size) throws Exception {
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
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.code()));

            verifyNoInteractions(mergeRequestService);
        }

        @Test
        void shouldRejectRequestWithoutStatus() throws Exception {
            // When
            ResultActions result = mockMvc.perform(get(URL));

            // Then
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.code()));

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
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.code()));

            verifyNoInteractions(mergeRequestService);
        }

        @Test
        void shouldReturnInternalServerErrorWhenServiceFails() throws Exception {
            // Given
            GitLabMergeRequestStatus status = GitLabMergeRequestStatus.OPEN;
            PageRequest pageable = PageRequest.of(0, 20);

            when(mergeRequestService.getMergeRequests(new MergeRequestSearchCriteria(status, null, null), pageable))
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

            verify(mergeRequestService).getMergeRequests(new MergeRequestSearchCriteria(status, null, null), pageable);
        }
    }

    @Nested
    class GetMergeRequestComments {

        @Test
        void shouldReturnMergeRequestComments() throws Exception {
            // Given
            MergeRequestCommentResponse comment = new MergeRequestCommentResponse(
                    101L,
                    "discussion-1",
                    123L,
                    "Alex",
                    "https://example.com/avatar.png",
                    "Review comment",
                    null,
                    null,
                    null,
                    null,
                    null
            );
            when(mergeRequestCommentService.getMergeRequestComments(1L, 42L)).thenReturn(List.of(comment));

            // When
            ResultActions result = mockMvc.perform(get(URL + "/1/42/comments"));

            // Then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].noteId").value(101))
                    .andExpect(jsonPath("$[0].authorAvatarUrl").value("https://example.com/avatar.png"))
                    .andExpect(jsonPath("$[0].body").value("Review comment"));
            verify(mergeRequestCommentService).getMergeRequestComments(1L, 42L);
        }

        @ParameterizedTest
        @CsvSource({"0, 42", "1, -1", "abc, 42"})
        void shouldRejectInvalidCommentPathVariables(String projectId, String mergeRequestNumber) throws Exception {
            // Given
            MockHttpServletRequestBuilder request = get(
                    URL + "/{projectId}/{mergeRequestNumber}/comments", projectId, mergeRequestNumber
            );

            // When
            ResultActions result = mockMvc.perform(request);

            // Then
            result.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_REQUEST.code()));
            verifyNoInteractions(mergeRequestCommentService);
        }
    }
}
