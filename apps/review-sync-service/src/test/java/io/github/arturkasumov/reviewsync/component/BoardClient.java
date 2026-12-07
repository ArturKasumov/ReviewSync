package io.github.arturkasumov.reviewsync.component;

import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

final class BoardClient implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final String baseUrl;
    private final JsonMapper json;

    BoardClient(String baseUrl, JsonMapper json) {
        this.baseUrl = baseUrl;
        this.json = json;
    }

    HttpResponse<String> sendMergeRequest(String action, long mergeRequestId, String title, String url)
            throws IOException, InterruptedException {
        Map<String, Object> payload = Map.of(
                "object_kind", "merge_request",
                "project", Map.of("id", 123),
                "object_attributes", Map.of("iid", mergeRequestId, "action", action,
                        "title", title, "url", url));
        return sendSigned(json.writeValueAsString(payload));
    }

    HttpResponse<String> sendSigned(String body) throws IOException, InterruptedException {
        return sendSigned(body, ReviewBoardTestContext.SIGNING_TOKEN);
    }

    HttpResponse<String> sendSigned(String body, String signingToken) throws IOException, InterruptedException {
        String deliveryId = UUID.randomUUID().toString();
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        HttpRequest request = webhook(body)
                .header("webhook-id", deliveryId)
                .header("webhook-timestamp", timestamp)
                .header("webhook-signature", sign(deliveryId, timestamp, body, signingToken))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> sendWithSecretTokenOnly(String body) throws IOException, InterruptedException {
        HttpRequest request = webhook(body).header("X-Gitlab-Token", "test-only-secret-token").build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> getMergeRequests(String state, int page, int size) throws IOException, InterruptedException {
        HttpRequest request = request("/api/v1/merge-requests?status=" + state
                + "&page=" + page + "&size=" + size).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    SseSubscription connect() throws IOException, InterruptedException {
        HttpRequest request = request("/api/v1/events").header("Accept", "text/event-stream").GET().build();
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() != 200) {
            response.body().close();
            throw new IOException("SSE returned HTTP " + response.statusCode());
        }
        return new SseSubscription(response.body());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(TIMEOUT);
    }

    private HttpRequest.Builder webhook(String body) {
        return request("/api/v1/webhooks/gitlab").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private static String sign(String deliveryId, String timestamp, String body, String signingToken) {
        try {
            byte[] key = Base64.getDecoder().decode(signingToken.substring("whsec_".length()));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] digest = mac.doFinal((deliveryId + "." + timestamp + "." + body).getBytes(StandardCharsets.UTF_8));
            return "v1," + Base64.getEncoder().encodeToString(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not sign test webhook", e);
        }
    }

    @Override
    public void close() {
        client.shutdownNow();
    }
}
