package pl.bkubiak.bkrynek.market;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class RynekPresence implements AutoCloseable {
    public static final long INTERVAL_SECONDS = 30;
    private static final int MAX_RESPONSE_BYTES = 4096;
    private static final byte[] BODY = "{}".getBytes(StandardCharsets.UTF_8);
    private final URI endpoint;
    private final int timeoutMillis;
    private final String sessionId;
    private final ScheduledExecutorService worker;
    private boolean started, closed;
    private HttpURLConnection active;

    public RynekPresence() { this(null, 5000); }

    RynekPresence(URI endpoint, int timeoutMillis) {
        this.endpoint = endpoint;
        this.timeoutMillis = timeoutMillis;
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        sessionId = HexFormat.of().formatHex(random);
        worker = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "bkrynek-presence");
            thread.setDaemon(true);
            return thread;
        });
    }

    public synchronized void start() {
        if (endpoint == null || started || closed) return;
        started = true;
        worker.scheduleWithFixedDelay(this::sendQuietly, 0, INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void sendQuietly() {
        try { sendHeartbeat(); }
        catch (IOException ignored) {   }
    }

    boolean sendHeartbeat() throws IOException {
        HttpURLConnection connection;
        synchronized (this) {
            if (endpoint == null || closed || active != null) return false;
            connection = (HttpURLConnection) endpoint.toURL().openConnection();
            active = connection;
        }
        try {
            connection.setRequestMethod("POST");
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(timeoutMillis);
            connection.setReadTimeout(timeoutMillis);
            connection.setUseCaches(false);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("User-Agent", "Rynek");
            connection.setRequestProperty("x-bk-client-id", sessionId);
            connection.setRequestProperty("x-bk-client-variant", "Rynek");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(BODY.length);
            synchronized (this) { if (closed) return false; }
            try (var output = connection.getOutputStream()) { output.write(BODY); }
            if (connection.getResponseCode() != 200) return false;
            try (var input = connection.getInputStream()) {
                byte[] response = input.readNBytes(MAX_RESPONSE_BYTES + 1);
                if (response.length > MAX_RESPONSE_BYTES) return false;
                try {
                    var json = JsonParser.parseString(new String(response, StandardCharsets.UTF_8)).getAsJsonObject();
                    var ok = json.get("ok");
                    return ok != null && ok.isJsonPrimitive() && ok.getAsJsonPrimitive().isBoolean() && ok.getAsBoolean();
                } catch (RuntimeException malformed) { return false; }
            }
        } finally {
            connection.disconnect();
            synchronized (this) { if (active == connection) active = null; }
        }
    }

    @Override public void close() {
        HttpURLConnection connection;
        synchronized (this) {
            closed = true;
            connection = active;
        }
        worker.shutdownNow();
        if (connection != null) connection.disconnect();
    }
}
