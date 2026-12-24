package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.response.GitLabUserResponse;
import io.github.arturkasumov.reviewsync.service.GitLabUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GitLabUserController.class)
class GitLabUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GitLabUserService gitLabUserService;

    @Test
    void shouldReturnKnownGitLabUsers() throws Exception {
        // Given
        when(gitLabUserService.getUsers()).thenReturn(List.of(new GitLabUserResponse(42L, "Alex", null)));

        // When
        ResultActions result = mockMvc.perform(get("/api/v1/users"));

        // Then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(42))
                .andExpect(jsonPath("$[0].name").value("Alex"));
    }
}
