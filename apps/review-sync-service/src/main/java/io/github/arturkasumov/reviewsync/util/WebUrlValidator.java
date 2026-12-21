package io.github.arturkasumov.reviewsync.util;

import lombok.experimental.UtilityClass;

import java.net.URI;
import java.net.URISyntaxException;

@UtilityClass
public final class WebUrlValidator {

    private static final String HTTP = "http";
    private static final String HTTPS = "https";

    public static boolean isValidUrl(String url) {
        if (url == null) {
            return false;
        }
        try {
            URI uri = new URI(url);
            return uri.getHost() != null
                    && (HTTPS.equalsIgnoreCase(uri.getScheme()) || HTTP.equalsIgnoreCase(uri.getScheme()));
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
