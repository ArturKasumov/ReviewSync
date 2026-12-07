package io.github.arturkasumov.reviewsync.component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

final class SseSubscription implements AutoCloseable {

    private final InputStream body;
    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();

    SseSubscription(InputStream body) {
        this.body = body;
        Thread.ofVirtual().start(this::readEvents);
    }

    private void readEvents() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("event:")) {
                    events.add(line.substring("event:".length()).strip());
                }
            }
        } catch (IOException e) {
            events.add("SSE disconnected: " + e.getMessage());
        }
    }

    String nextEvent() throws InterruptedException {
        return events.poll(10, TimeUnit.SECONDS);
    }

    @Override
    public void close() throws IOException {
        body.close();
    }
}
