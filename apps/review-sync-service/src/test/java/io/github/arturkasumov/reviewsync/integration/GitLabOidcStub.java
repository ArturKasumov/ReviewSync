package io.github.arturkasumov.reviewsync.integration;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;

final class GitLabOidcStub implements AutoCloseable {

    private final RSAKey key;
    private final HttpServer server;

    GitLabOidcStub() throws IOException, JOSEException {
        key = new RSAKeyGenerator(2048).keyID("test-key").generate();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/.well-known/openid-configuration",
                exchange -> reply(
                        exchange, """
                                  {"issuer":"%1$s","authorization_endpoint":"%1$s/authorize","token_endpoint":"%1$s/token",
                                  "jwks_uri":"%1$s/jwks","userinfo_endpoint":"%1$s/userinfo",
                                  "response_types_supported":["code"],"subject_types_supported":["public"],
                                  "id_token_signing_alg_values_supported":["RS256"]}
                                  """.formatted(issuer())
                )
        );
        server.createContext("/jwks", exchange -> reply(exchange, "{\"keys\":[" + key.toPublicJWK().toJSONString() + "]}"));
        server.createContext("/token", this::token);
        server.createContext(
                "/userinfo", exchange -> reply(exchange, """
                                                         {"sub":"77","name":"Test User","preferred_username":"test-user"}
                                                         """)
        );
        server.start();
    }

    String issuer() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private void token(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String nonce = Arrays.stream(body.split("&"))
                .filter(parameter -> parameter.startsWith("code="))
                .map(parameter -> URLDecoder.decode(parameter.substring(5), StandardCharsets.UTF_8))
                .findFirst().orElseThrow();
        var claims = new JWTClaimsSet.Builder()
                .subject("77")
                .issuer(issuer())
                .audience("test-client")
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("nonce", nonce)
                .claim("name", "Test User")
                .claim("preferred_username", "test-user")
                .build();
        var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
        try {
            token.sign(new RSASSASigner(key));
        } catch (JOSEException exception) {
            throw new IOException(exception);
        }
        reply(exchange, """
                        {"access_token":"test-access","token_type":"Bearer","expires_in":300,
                        "scope":"openid profile","id_token":"%s"}
                        """.formatted(token.serialize()));
    }

    private static void reply(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
