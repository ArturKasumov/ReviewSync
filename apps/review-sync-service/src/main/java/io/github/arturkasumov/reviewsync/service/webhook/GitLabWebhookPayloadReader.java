package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import io.github.arturkasumov.reviewsync.exception.MalformedGitLabWebhookException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.core.exc.InputCoercionException;
import tools.jackson.core.exc.StreamConstraintsException;
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.exc.InvalidDefinitionException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class GitLabWebhookPayloadReader {

    private final JsonMapper webhookMapper;

    public GitLabWebhookPayloadReader(@Qualifier("webhookJsonMapper") JsonMapper webhookMapper) {
        this.webhookMapper = webhookMapper;
    }

    public <T> T readPayload(byte[] body, Class<T> type) {
        JsonNode payload = getJsonNode(body);

        if (payload.isNull() || payload.isMissingNode()) {
            throw new InvalidGitLabWebhookException();
        }

        try {
            return webhookMapper.treeToValue(payload, type);
        } catch (InvalidDefinitionException exception) {
            throw exception;
        } catch (DatabindException | InputCoercionException exception) {
            throw new MalformedGitLabWebhookException(exception);
        }
    }

    private JsonNode getJsonNode(byte[] body) {
        try {
            return webhookMapper.readTree(body);
        } catch (StreamReadException | MismatchedInputException | StreamConstraintsException exception) {
            throw new MalformedGitLabWebhookException(exception);
        }
    }
}
