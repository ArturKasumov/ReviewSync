package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.dto.response.GitLabUserResponse;
import io.github.arturkasumov.reviewsync.repository.GitLabUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class GitLabUserServiceTest {

    @Test
    void shouldReturnUsersSortedByName() {
        // Given
        GitLabUserRepository gitLabUserRepository = mock(GitLabUserRepository.class);
        when(gitLabUserRepository.findAll(Sort.by(GitLabUserEntity.Fields.name)))
                .thenReturn(
                        List.of(
                                new GitLabUserEntity(7L, "Alex", null),
                                new GitLabUserEntity(8L, "Sam", null)
                        )
                );

        // When
        List<GitLabUserResponse> users = new GitLabUserService(gitLabUserRepository).getUsers();

        // Then
        assertThat(users).containsExactly(new GitLabUserResponse(7L, "Alex", null), new GitLabUserResponse(8L, "Sam", null));
    }
}
