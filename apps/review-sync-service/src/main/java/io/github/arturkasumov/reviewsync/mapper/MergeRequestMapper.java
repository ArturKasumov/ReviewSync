package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.dto.*;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Component
public class MergeRequestMapper {

    public OpenMergeRequestData toOpenMergeRequestData(GitLabMergeRequestWebhookPayload payload) {
        GitLabProject project = payload.project();
        GitLabUser author = payload.user();
        GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes attributes = payload.objectAttributes();
        return new OpenMergeRequestData(
                attributes.id(),
                attributes.mergeRequestNumber(),
                attributes.title(),
                attributes.url(),
                new ProjectData(project.projectId(), project.name(), project.url()),
                new UserData(author.id(), author.name(), author.avatarUrl()),
                payload.reviewers() == null ? List.of() : toReviewerData(payload.reviewers())
        );
    }

    public List<ReviewerData> toReviewerData(List<GitLabMergeRequestWebhookPayload.Reviewer> reviewers) {
        if (CollectionUtils.isEmpty(reviewers)) {
            return List.of();
        }
        return reviewers.stream()
                .map(
                        reviewer -> new ReviewerData(
                                new UserData(reviewer.id(), reviewer.name(), reviewer.avatarUrl()),
                                reviewer.state()
                        )
                )
                .toList();
    }

    public MergeRequestEntity toMergeRequestEntity(OpenMergeRequestData data, GitLabUserEntity author) {
        MergeRequestEntity request = new MergeRequestEntity();
        request.setId(data.id());
        request.setProjectId(data.project().id());
        request.setMergeRequestNumber(data.mergeRequestNumber());
        request.setAuthor(author);
        request.setTitle(data.title());
        request.setUrl(data.url());
        request.setStatus(GitLabMergeRequestStatus.OPEN);
        return request;
    }

    public MergeRequestResponse toMergeRequestResponse(MergeRequestEntity mergeRequest,
                                                       Set<MergeRequestCommentAuthor> commentAuthors) {
        return new MergeRequestResponse(
                mergeRequest.getId(),
                mergeRequest.getProjectId(),
                mergeRequest.getProject().getName(),
                mergeRequest.getMergeRequestNumber(),
                mergeRequest.getTitle(),
                mergeRequest.getUrl(),
                mergeRequest.getAuthor().getName(),
                mergeRequest.getAuthor().getAvatarUrl(),
                mergeRequest.getStatus(),
                mergeRequest.getReviewers().keySet().stream()
                        .sorted(Comparator.comparing(GitLabUserEntity::getName))
                        .map(
                                user -> new MergeRequestResponse.ReviewerResponse(
                                        user.getId(),
                                        user.getName(),
                                        user.getAvatarUrl(),
                                        mergeRequest.getReviewers().get(user),
                                        commentAuthors
                                                .contains(new MergeRequestCommentAuthor(mergeRequest.getId(), user.getId()))
                                )
                        )
                        .toList()
        );
    }
}
