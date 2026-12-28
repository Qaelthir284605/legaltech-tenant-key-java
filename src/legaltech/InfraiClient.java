package legaltech;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    private final LayeredConfig config;
    private final HttpClient http;

    public InfraiClient(LayeredConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    }

    public String request(String method, String path, String body) throws IOException, InterruptedException {
        return requestWithKey(config.apiKey(), method, path, body);
    }

    public String requestWithKey(String bearerKey, String method, String path, String body) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(config.baseUrl() + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + bearerKey)
                    .header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (response.statusCode() == 429 && attempt < config.maxRetries()) {
                long retryAfter = response.headers().firstValueAsLong("Retry-After").orElse(config.initialBackoffMillis() / 1000);
                Thread.sleep(Math.max(1L, retryAfter) * 1000L);
                attempt++;
                continue;
            }
            boolean ok = envelope.contains("\"ok\":true");
            if (!ok) {
                throw new InfraiException(extractError(envelope), response.statusCode());
            }
            if (response.statusCode() >= 500) {
                throw new IOException("Infrai transport status " + response.statusCode());
            }
            return envelope;
        }
    }

    private static String extractError(String envelope) {
        int code = envelope.indexOf("\"code\"");
        if (code < 0) return "Infrai request rejected";
        int colon = envelope.indexOf(':', code);
        int first = envelope.indexOf('"', colon + 1);
        int last = envelope.indexOf('"', first + 1);
        return first >= 0 && last > first ? envelope.substring(first + 1, last) : "Infrai request rejected";
    }

    public static final class InfraiException extends IOException {
        private final int status;
        public InfraiException(String message, int status) { super(message); this.status = status; }
        public int status() { return status; }
    }
}
