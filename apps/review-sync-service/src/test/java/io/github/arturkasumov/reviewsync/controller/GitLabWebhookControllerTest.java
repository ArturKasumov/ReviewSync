package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabDeliveryHeaders;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabWebhookPayload;
import io.github.arturkasumov.reviewsync.exception.GitLabProjectNotConfiguredException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabSignatureException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.service.webhook.GitLabSignatureVerifier;
import io.github.arturkasumov.reviewsync.service.webhook.GitLabWebhookPayloadReader;
import io.github.arturkasumov.reviewsync.service.webhook.GitLabWebhookService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;

import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(GitLabWebhookController.class)
@MockitoBean(types = {SecurityFilterChain.class, ClientRegistrationRepository.class})
class GitLabWebhookControllerTest {

    private static final String URL = "/api/v1/webhooks/gitlab";

    private static final String DELIVERY_ID = "delivery-123";
    private static final String TIMESTAMP = "1796900000";
    private static final String SIGNATURE = "v1,test-signature";

    private static final long PROJECT_ID = 123L;

    private static final byte[] BODY = """
                                       {
                                           "object_kind": "merge_request",
                                           "project": {
                                               "id": 123
                                           },
                                           "object_attributes": {
                                               "action": "open",
                                               "id": 1000,
                                               "title": "Add webhook support"
                                           }
                                       }
                                       """.getBytes(StandardCharsets.UTF_8);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GitLabSignatureVerifier signatureVerifier;

    @MockitoBean
    private GitLabWebhookPayloadReader payloadReader;

    @MockitoBean
    private GitLabWebhookService webhookService;

    @Test
    void shouldAcceptWebhookWhenRequestIsValid() throws Exception {
        // Given
        GitLabWebhookPayload payload = createPayload();
        GitLabDeliveryHeaders expectedHeaders = new GitLabDeliveryHeaders(
                DELIVERY_ID,
                TIMESTAMP,
                SIGNATURE
        );

        // When / Then
        mockMvc.perform(createRequest())
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        InOrder inOrder = inOrder(payloadReader, signatureVerifier, webhookService);

        inOrder.verify(payloadReader).readPayload(aryEq(BODY), eq(GitLabWebhookPayload.class));
        inOrder.verify(signatureVerifier).verify(eq(payload.project()), eq(expectedHeaders), aryEq(BODY));
        inOrder.verify(webhookService).applyWebhook(payload);
    }

    @Test
    void shouldRejectWebhookWhenRequestBodyIsMissing() throws Exception {
        // When / Then
        mockMvc.perform(
                post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("webhook-id", DELIVERY_ID)
                        .header("webhook-timestamp", TIMESTAMP)
                        .header("webhook-signature", SIGNATURE)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(payloadReader, signatureVerifier, webhookService);
    }

    @Test
    void shouldRejectWebhookWhenPayloadIsInvalid() throws Exception {
        // Given
        when(payloadReader.readPayload(aryEq(BODY), eq(GitLabWebhookPayload.class)))
                .thenThrow(new InvalidGitLabWebhookException());

        // When / Then
        mockMvc.perform(createRequest())
                .andExpect(status().isBadRequest());

        verifyNoInteractions(signatureVerifier, webhookService);
    }

    @Test
    void shouldRejectWebhookWhenSignatureIsInvalid() throws Exception {
        // Given
        GitLabWebhookPayload payload = createPayload();
        GitLabProject project = payload.project();

        doThrow(new InvalidGitLabSignatureException())
                .when(signatureVerifier)
                .verify(
                        eq(project),
                        any(GitLabDeliveryHeaders.class),
                        aryEq(BODY)
                );

        // When / Then
        mockMvc.perform(createRequest())
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(webhookService);
    }

    @Test
    void shouldRejectWebhookWhenProjectIsNotConfigured() throws Exception {
        // Given
        GitLabWebhookPayload payload = createPayload();
        GitLabProject project = payload.project();

        doThrow(new GitLabProjectNotConfiguredException())
                .when(signatureVerifier)
                .verify(
                        eq(project),
                        any(GitLabDeliveryHeaders.class),
                        aryEq(BODY)
                );

        // When / Then
        mockMvc.perform(createRequest())
                .andExpect(status().isForbidden());

        verifyNoInteractions(webhookService);
    }

    @Test
    void shouldReturnInternalServerErrorWhenWebhookProcessingFails() throws Exception {
        // Given
        GitLabWebhookPayload payload = createPayload();

        doThrow(new IllegalStateException("Unexpected error"))
                .when(webhookService)
                .applyWebhook(payload);

        // When / Then
        mockMvc.perform(createRequest())
                .andExpect(status().isInternalServerError());
    }

    private GitLabWebhookPayload createPayload() {
        GitLabWebhookPayload payload = mock(GitLabWebhookPayload.class);

        GitLabProject project = new GitLabProject(PROJECT_ID, "ReviewSync", "https://gitlab.example.com/team/review-sync");

        when(payload.project()).thenReturn(project);

        when(payloadReader.readPayload(aryEq(BODY), eq(GitLabWebhookPayload.class))).thenReturn(payload);

        return payload;
    }

    private MockHttpServletRequestBuilder createRequest() {
        return post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .header("webhook-id", DELIVERY_ID)
                .header("webhook-timestamp", TIMESTAMP)
                .header("webhook-signature", SIGNATURE)
                .content(BODY);
    }
}
