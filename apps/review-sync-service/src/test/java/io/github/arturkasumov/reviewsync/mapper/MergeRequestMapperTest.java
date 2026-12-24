package io.github.arturkasumov.reviewsync.mapper;

import io.github.arturkasumov.reviewsync.domain.GitLabUserEntity;
import io.github.arturkasumov.reviewsync.domain.MergeRequestEntity;
import io.github.arturkasumov.reviewsync.domain.ProjectEntity;
import io.github.arturkasumov.reviewsync.dto.*;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload.GitLabMergeRequestAttributes;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabMergeRequestWebhookPayload.Reviewer;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabUser;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse;
import io.github.arturkasumov.reviewsync.dto.response.MergeRequestResponse.ReviewerResponse;
import io.github.arturkasumov.reviewsync.enums.GitLabMergeRequestStatus;
import io.github.arturkasumov.reviewsync.enums.GitLabWebhookObjectKind;
import io.github.arturkasumov.reviewsync.enums.ReviewerState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MergeRequestMapperTest {

    private static final String PROJECT_URL = "https://gitlab.example.com/team/review-sync";
    private static final String MERGE_REQUEST_URL = PROJECT_URL + "/-/merge_requests/42";
    private static final String AUTHOR_AVATAR_URL = "https://gitlab.example.com/avatar/327.png";
    private static final String REVIEWER_AVATAR_URL = "https://gitlab.example.com/avatar/456.png";

    private final MergeRequestMapper sut = new MergeRequestMapper();

    @Test
    void shouldMapGitLabMergeRequestWebhookPayloadToOpenMergeRequestData() {
        // Given
        GitLabMergeRequestWebhookPayload payload = createWebhookPayload(
                List.of(new Reviewer(456L, "Alex Smith", REVIEWER_AVATAR_URL, ReviewerState.REVIEW_STARTED))
        );

        // When
        OpenMergeRequestData result = sut.toOpenMergeRequestData(payload);

        // Then
        assertThat(result).isEqualTo(
                new OpenMergeRequestData(
                        9042L,
                        42L,
                        "Add user validation",
                        MERGE_REQUEST_URL,
                        new ProjectData(10L, "ReviewSync", PROJECT_URL),
                        new UserData(327L, "John Smith", AUTHOR_AVATAR_URL),
                        List.of(
                                new ReviewerData(
                                        new UserData(456L, "Alex Smith", REVIEWER_AVATAR_URL),
                                        ReviewerState.REVIEW_STARTED
                                )
                        )
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldMapGitLabMergeRequestWebhookPayloadToOpenMergeRequestDataWithoutReviewers(List<Reviewer> reviewers) {
        // Given
        GitLabMergeRequestWebhookPayload payload = createWebhookPayload(reviewers);

        // When
        OpenMergeRequestData result = sut.toOpenMergeRequestData(payload);

        // Then
        assertThat(result).isEqualTo(
                new OpenMergeRequestData(
                        9042L,
                        42L,
                        "Add user validation",
                        MERGE_REQUEST_URL,
                        new ProjectData(10L, "ReviewSync", PROJECT_URL),
                        new UserData(327L, "John Smith", AUTHOR_AVATAR_URL),
                        List.of()
                )
        );
    }

    @Test
    void shouldMapReviewerToReviewerData() {
        // Given
        List<Reviewer> reviewers = List.of(
                new Reviewer(456L, "Alex Smith", REVIEWER_AVATAR_URL, ReviewerState.APPROVED),
                new Reviewer(789L, "Sam Brown", null, null)
        );

        // When
        List<ReviewerData> result = sut.toReviewerData(reviewers);

        // Then
        assertThat(result).containsExactly(
                new ReviewerData(new UserData(456L, "Alex Smith", REVIEWER_AVATAR_URL), ReviewerState.APPROVED),
                new ReviewerData(new UserData(789L, "Sam Brown", null), null)
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldMapReviewerToReviewerDataWhenReviewersAreMissing(List<Reviewer> reviewers) {
        // When
        List<ReviewerData> result = sut.toReviewerData(reviewers);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void shouldMapOpenMergeRequestDataToMergeRequestEntity() {
        // Given
        GitLabUserEntity author = new GitLabUserEntity(327L, "John Smith", AUTHOR_AVATAR_URL);
        OpenMergeRequestData data = new OpenMergeRequestData(
                9042L,
                42L,
                "Add user validation",
                MERGE_REQUEST_URL,
                new ProjectData(10L, "ReviewSync", PROJECT_URL),
                new UserData(327L, "John Smith", AUTHOR_AVATAR_URL),
                List.of()
        );

        // When
        MergeRequestEntity result = sut.toMergeRequestEntity(data, author);

        // Then
        assertThat(result.getId()).isEqualTo(data.id());
        assertThat(result.getProjectId()).isEqualTo(data.project().id());
        assertThat(result.getMergeRequestNumber()).isEqualTo(data.mergeRequestNumber());
        assertThat(result.getAuthor()).isSameAs(author);
        assertThat(result.getTitle()).isEqualTo(data.title());
        assertThat(result.getUrl()).isEqualTo(data.url());
        assertThat(result.getStatus()).isEqualTo(GitLabMergeRequestStatus.OPEN);
        assertThat(result.getReviewers()).isEmpty();
        assertThat(result.isNew()).isTrue();
    }

    @Test
    void shouldMapMergeRequestEntityToMergeRequestResponse() {
        // Given
        MergeRequestEntity request = new MergeRequestEntity();
        request.setId(9042L);
        request.setProjectId(10L);
        ReflectionTestUtils.setField(request, "project", new ProjectEntity(10L, "ReviewSync", PROJECT_URL, false));
        request.setMergeRequestNumber(42L);
        request.setTitle("Add user validation");
        request.setUrl(MERGE_REQUEST_URL);
        request.setAuthor(new GitLabUserEntity(327L, "John Smith", AUTHOR_AVATAR_URL));
        request.setStatus(GitLabMergeRequestStatus.OPEN);
        request.getReviewers().put(new GitLabUserEntity(400L, "Sam Brown", null), ReviewerState.UNREVIEWED);
        request.getReviewers().put(new GitLabUserEntity(456L, "Alex Smith", REVIEWER_AVATAR_URL), ReviewerState.APPROVED);

        Set<MergeRequestCommentAuthor> commentAuthors = Set.of(
                new MergeRequestCommentAuthor(9042L, 456L),
                new MergeRequestCommentAuthor(9043L, 400L),
                new MergeRequestCommentAuthor(9042L, 327L)
        );

        // When
        MergeRequestResponse result = sut.toMergeRequestResponse(request, commentAuthors);

        // Then
        assertThat(result).isEqualTo(
                new MergeRequestResponse(
                        9042L,
                        10L,
                        "ReviewSync",
                        42L,
                        "Add user validation",
                        MERGE_REQUEST_URL,
                        "John Smith",
                        AUTHOR_AVATAR_URL,
                        GitLabMergeRequestStatus.OPEN,
                        List.of(
                                new ReviewerResponse(456L, "Alex Smith", REVIEWER_AVATAR_URL, ReviewerState.APPROVED, true),
                                new ReviewerResponse(400L, "Sam Brown", null, ReviewerState.UNREVIEWED, false)
                        )
                )
        );
    }

    private GitLabMergeRequestWebhookPayload createWebhookPayload(List<Reviewer> reviewers) {
        return new GitLabMergeRequestWebhookPayload(
                GitLabWebhookObjectKind.MERGE_REQUEST.getValue(),
                new GitLabProject(10L, "ReviewSync", PROJECT_URL),
                new GitLabUser(327L, "John Smith", AUTHOR_AVATAR_URL),
                reviewers,
                new GitLabMergeRequestAttributes(
                        GitLabMergeRequestStatus.OPEN,
                        9042L,
                        42L,
                        "Add user validation",
                        MERGE_REQUEST_URL
                )
        );
    }
}
