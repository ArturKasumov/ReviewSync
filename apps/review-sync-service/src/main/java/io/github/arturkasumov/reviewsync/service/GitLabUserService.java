package io.github.arturkasumov.reviewsync.service;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.dto.UserData;
import io.github.arturkasumov.reviewsync.repository.GitLabUserRepository;
import lombok.RequiredArgsConstructor;
import io.github.arturkasumov.reviewsync.dto.response.GitLabUserResponse;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GitLabUserService {

    private final GitLabUserRepository gitLabUserRepository;

    @Transactional(readOnly = true)
    public List<GitLabUserResponse> getUsers() {
        return gitLabUserRepository.findAll(Sort.by(GitLabUserEntity.Fields.name)).stream()
                .map(user -> new GitLabUserResponse(user.getId(), user.getName(), user.getAvatarUrl()))
                .toList();
    }

    public GitLabUserEntity findOrCreateUser(UserData user) {
        return gitLabUserRepository.findById(user.id())
                .orElseGet(
                        () -> gitLabUserRepository.save(
                                new GitLabUserEntity(user.id(), user.name(), user.avatarUrl())
                        )
                );
    }
}
