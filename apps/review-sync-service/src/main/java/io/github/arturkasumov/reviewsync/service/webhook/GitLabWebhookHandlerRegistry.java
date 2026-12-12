package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.service.webhook.handler.GitLabWebhookHandler;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class GitLabWebhookHandlerRegistry {

    private final Map<String, GitLabWebhookHandler> handlersByObjectKind;

    public GitLabWebhookHandlerRegistry(List<GitLabWebhookHandler> handlers) {
        handlersByObjectKind = handlers.stream().collect(
                Collectors.toUnmodifiableMap(GitLabWebhookHandler::objectKind, Function.identity())
        );
    }

    public Optional<GitLabWebhookHandler> getHandler(String objectKind) {
        return Optional.ofNullable(handlersByObjectKind.get(objectKind));
    }
}
