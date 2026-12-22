package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.dto.AuthorData;
import io.github.arturkasumov.reviewsync.dto.OpenMergeRequestData;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import org.springframework.stereotype.Component;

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
                new OpenMergeRequestData.ProjectData(project.projectId(), project.name(), project.url()),
                new AuthorData(author.id(), author.name(), author.avatarUrl())
        );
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

    public MergeRequestResponse toMergeRequestResponse(MergeRequestEntity mergeRequest) {
        return new MergeRequestResponse(
                mergeRequest.getId(),
                mergeRequest.getProjectId(),
                mergeRequest.getMergeRequestNumber(),
                mergeRequest.getTitle(),
                mergeRequest.getUrl(),
                mergeRequest.getAuthor().getName(),
                mergeRequest.getAuthor().getAvatarUrl(),
                mergeRequest.getStatus()
        );
    }
}
