package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.enums.ErrorCode;
import io.github.arturkasumov.reviewsync.service.sse.MergeRequestSseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ReviewEventsController.class)
@MockitoBean(types = {SecurityFilterChain.class, ClientRegistrationRepository.class})
class ReviewEventsControllerTest {

    private static final String URL = "/api/v1/events";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MergeRequestSseService mergeRequestSseService;

    @Test
    void shouldSubscribeToReviewEvents() throws Exception {
        // Given
        SseEmitter emitter = new SseEmitter();

        when(mergeRequestSseService.subscribe(anyString()))
                .thenReturn(emitter);

        // When
        ResultActions result = mockMvc.perform(
                get(URL)
                        .accept(MediaType.TEXT_EVENT_STREAM)
        );

        // Then
        try {
            result.andExpect(status().isOk())
                    .andExpect(request().asyncStarted())
                    .andExpect(
                            content().contentTypeCompatibleWith(
                                    MediaType.TEXT_EVENT_STREAM
                            )
                    )
                    .andExpect(
                            header().string(
                                    HttpHeaders.CACHE_CONTROL, "no-cache"
                            )
                    )
                    .andExpect(
                            header().string(
                                    "X-Accel-Buffering", "no"
                            )
                    );

            verify(mergeRequestSseService).subscribe(anyString());
        } finally {
            emitter.complete();
        }
    }

    @Test
    void shouldReturnInternalServerErrorWhenSubscriptionFails()
            throws Exception {
        // Given
        IOException exception = new IOException("Failed to subscribe");

        when(mergeRequestSseService.subscribe(anyString()))
                .thenThrow(exception);

        // When
        ResultActions result = mockMvc.perform(
                get(URL)
                        .accept(MediaType.TEXT_EVENT_STREAM)
        );

        // Then
        result.andExpect(status().isInternalServerError())
                .andExpect(request().asyncNotStarted())
                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )
                .andExpect(
                        jsonPath("$.code")
                                .value(ErrorCode.INTERNAL_ERROR.code())
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(ErrorCode.INTERNAL_ERROR.defaultMessage())
                )
                .andExpect(jsonPath("$.details").doesNotExist());

        verify(mergeRequestSseService).subscribe(anyString());
    }
}
