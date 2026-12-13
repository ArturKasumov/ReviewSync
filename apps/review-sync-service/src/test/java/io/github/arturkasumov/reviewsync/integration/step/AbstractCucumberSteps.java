package io.github.arturkasumov.reviewsync.integration.step;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.test.web.servlet.client.RestTestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.util.Base64;

import static java.nio.charset.StandardCharsets.UTF_8;

@RequiredArgsConstructor
@Getter
public abstract class AbstractCucumberSteps {

    public static final String GITLAB_WEBHOOK_PATH = "/api/v1/webhooks/gitlab";
    public static final String MERGE_REQUESTS_PATH = "/api/v1/merge-requests";

    public static final long PROJECT_ID = 123L;

    public static final String HMAC_ALGORITHM = "HmacSHA256";
    public static final String SIGNING_TOKEN_PREFIX = "whsec_";

    private final RestTestClient restTestClient;

    protected static String signWebhook(String signingToken,
                                        String deliveryId,
                                        String timestamp,
                                        byte[] body)
            throws GeneralSecurityException {
        byte[] key = Base64.getDecoder().decode(signingToken.substring(SIGNING_TOKEN_PREFIX.length()));
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
        mac.update((deliveryId + "." + timestamp + ".").getBytes(UTF_8));
        return "v1," + Base64.getEncoder().encodeToString(mac.doFinal(body));
    }
}
