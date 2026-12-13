package io.github.arturkasumov.reviewsync.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class WebUrlValidatorTest {

    @ParameterizedTest
    @ValueSource(
            strings = {
                    "http://gitlab.example.com/group/project/-/merge_requests/42",
                    "https://gitlab.example.com/group/project/-/merge_requests/42",
                    "HtTpS://gitlab.example.com:8443/group/project/-/merge_requests/42?tab=changes#discussion"
            }
    )
    void shouldAcceptValidUrls(String url) {
        boolean isValid = WebUrlValidator.isValidUrl(url);
        assertThat(isValid).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                    "/group/project/-/merge_requests/42",
                    "//gitlab.example.com/group/project/-/merge_requests/42",
                    "http:/merge_requests/42",
                    "https:/merge_requests/42",
                    "ftp://gitlab.example.com/project",
                    "git://gitlab.example.com/project",
                    "   ",
                    "https://gitlab.example.com/invalid path"
            }
    )
    void shouldRejectInvalidUrls(String url) {
        boolean isValid = WebUrlValidator.isValidUrl(url);
        assertThat(isValid).isFalse();
    }
}
