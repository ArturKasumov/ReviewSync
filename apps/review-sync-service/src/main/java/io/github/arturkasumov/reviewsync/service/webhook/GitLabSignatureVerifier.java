package io.github.arturkasumov.reviewsync.service.webhook;

import io.github.arturkasumov.reviewsync.config.GitLabWebhookProperties;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabDeliveryHeaders;
import io.github.arturkasumov.reviewsync.dto.gitlab.GitLabProject;
import io.github.arturkasumov.reviewsync.exception.GitLabProjectNotConfiguredException;
import io.github.arturkasumov.reviewsync.exception.GitLabSignatureCalculationException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabSignatureException;
import io.github.arturkasumov.reviewsync.exception.InvalidGitLabWebhookException;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.springframework.util.StringUtils.hasText;

@Component
public class GitLabSignatureVerifier {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String SIGNING_TOKEN_PREFIX = "whsec_";
    private static final String SIGNATURE_VERSION_PREFIX = "v1,";
    private static final long TIMESTAMP_TOLERANCE_SECONDS = Duration.ofMinutes(5).toSeconds();
    private static final Pattern UNIX_TIMESTAMP_PATTERN = Pattern.compile("\\d{1,19}");

    private final Map<Long, SecretKeySpec> signingKeysByProjectId;

    public GitLabSignatureVerifier(GitLabWebhookProperties properties) {
        this.signingKeysByProjectId = properties.signingTokens().entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey,
                                entry -> decodeSigningKey(
                                        entry.getKey(),
                                        entry.getValue()
                                )
                        )
                );
    }

    public void verify(GitLabProject project, GitLabDeliveryHeaders headers, byte[] body) {
        if (project == null || project.projectId() <= 0) {
            throw new InvalidGitLabWebhookException();
        }
        SecretKeySpec signingKey = signingKeysByProjectId.get(project.projectId());
        if (signingKey == null) {
            throw new GitLabProjectNotConfiguredException();
        }
        validateHeaders(headers);
        byte[] expectedSignature = calculateSignature(signingKey, headers, body);
        if (!matchesSignature(expectedSignature, headers.signature())) {
            throw new InvalidGitLabSignatureException();
        }
    }

    private static boolean matchesSignature(byte[] expectedSignature, String signatureHeader) {
        for (String signature : signatureHeader.split("\\s+")) {
            if (MessageDigest.isEqual(expectedSignature, toUtf8Bytes(signature))) {
                return true;
            }
        }
        return false;
    }

    private static byte[] calculateSignature(SecretKeySpec signingKey,
                                             GitLabDeliveryHeaders headers,
                                             byte[] body) {

        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(signingKey);

            String signedContentPrefix = headers.deliveryId() + "." + headers.timestamp() + ".";

            mac.update(toUtf8Bytes(signedContentPrefix));

            byte[] digest = mac.doFinal(body);
            String encodedSignature = Base64.getEncoder().encodeToString(digest);

            return toUtf8Bytes(SIGNATURE_VERSION_PREFIX + encodedSignature);
        } catch (GeneralSecurityException e) {
            throw new GitLabSignatureCalculationException(e);
        }
    }

    private void validateHeaders(GitLabDeliveryHeaders headers) {
        if (!hasText(headers.deliveryId()) || !hasText(headers.signature()) || !isTimestampValid(headers.timestamp())) {
            throw new InvalidGitLabSignatureException();
        }
    }

    private boolean isTimestampValid(String timestamp) {
        if (timestamp == null || !UNIX_TIMESTAMP_PATTERN.matcher(timestamp).matches()) {
            return false;
        }

        try {
            long deliveryTimestamp = Long.parseLong(timestamp);
            long currentTimestamp = Instant.now().getEpochSecond();

            long earliestTimestamp = currentTimestamp - TIMESTAMP_TOLERANCE_SECONDS;
            long latestTimestamp = currentTimestamp + TIMESTAMP_TOLERANCE_SECONDS;

            return deliveryTimestamp >= earliestTimestamp && deliveryTimestamp <= latestTimestamp;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static SecretKeySpec decodeSigningKey(long projectId,
                                                  String token) {

        if (!token.startsWith(SIGNING_TOKEN_PREFIX) || token.length() == SIGNING_TOKEN_PREFIX.length()) {

            throw new IllegalArgumentException(
                    "Signing token for GitLab project " + projectId
                            + " must have the form whsec_<base64>"
            );
        }

        byte[] decodedKey;

        try {
            decodedKey = Base64.getDecoder()
                    .decode(token.substring(SIGNING_TOKEN_PREFIX.length()));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Signing token for GitLab project " + projectId + " must contain valid base64",
                    exception
            );
        }

        return new SecretKeySpec(decodedKey, HMAC_ALGORITHM);
    }

    private static byte[] toUtf8Bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
