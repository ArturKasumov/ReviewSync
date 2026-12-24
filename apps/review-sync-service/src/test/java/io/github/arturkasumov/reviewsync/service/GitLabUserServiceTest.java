package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.dto.response.GitLabUserResponse;
import io.github.arturkasumov.reviewsync.repository.GitLabUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GitLabUserServiceTest {

    @Mock
    private GitLabUserRepository gitLabUserRepository;

    @InjectMocks
    private GitLabUserService gitLabUserService;

    @Test
    void shouldReturnUsersSortedByName() {
        // Given
        when(gitLabUserRepository.findAll(Sort.by(GitLabUserEntity.Fields.name)))
                .thenReturn(
                        List.of(
                                new GitLabUserEntity(7L, "Alex", null),
                                new GitLabUserEntity(8L, "Sam", null)
                        )
                );

        // When
        List<GitLabUserResponse> users = gitLabUserService.getUsers();

        // Then
        assertThat(users)
                .containsExactly(
                        new GitLabUserResponse(7L, "Alex", null),
                        new GitLabUserResponse(8L, "Sam", null)
                );
    }
}
