package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.dto.AuthorData;
import io.github.arturkasumov.reviewsync.repository.GitLabUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GitLabUserService {

    private final GitLabUserRepository gitLabUserRepository;

    public GitLabUserEntity findOrCreateAuthor(AuthorData author) {
        return gitLabUserRepository.findById(author.id())
                .orElseGet(
                        () -> gitLabUserRepository.save(
                                new GitLabUserEntity(author.id(), author.name(), author.avatarUrl())
                        )
                );
    }
}
