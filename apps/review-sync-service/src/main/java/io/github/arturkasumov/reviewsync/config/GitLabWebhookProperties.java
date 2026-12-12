package io.github.arturkasumov.reviewsync.config;

import org.apache.commons.collections4.MapUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesBinding;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

@ConfigurationProperties("review-sync.gitlab")
public record GitLabWebhookProperties(
        Map<Long, String> signingTokens
) {

    public GitLabWebhookProperties {
        if (MapUtils.isEmpty(signingTokens)) {
            throw new IllegalArgumentException("Configure review-sync.gitlab.signing-tokens for at least one project");
        }
        if (signingTokens.keySet().stream().anyMatch(projectId -> projectId <= 0)) {
            throw new IllegalArgumentException("Configured GitLab project IDs must be positive");
        }
        signingTokens = Map.copyOf(signingTokens);
    }

    @Component
    @ConfigurationPropertiesBinding
    public static class SigningTokensConverter implements Converter<String, Map<Long, String>> {

        private final JsonMapper objectMapper = JsonMapper.builder().build();

        @Override
        public Map<Long, String> convert(String source) {
            try {
                return objectMapper.readValue(
                        source,
                        new TypeReference<>() {
                        }
                );
            } catch (JacksonException exception) {
                throw new IllegalArgumentException(
                        "Invalid GitLab signing tokens configuration",
                        exception
                );
            }
        }
    }
}
