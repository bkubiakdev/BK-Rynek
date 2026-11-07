package pl.bkubiak.bkrynek.market;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class RynekPresenceTest {
    HttpServer server;
    ExecutorService serverThreads;
    URI endpoint;
    AtomicInteger requests;
    AtomicReference<String> body, id, variant, minecraftVersion, userAgent;
    AtomicInteger responseCode;
    AtomicReference<String> response;
    CountDownLatch received;
    volatile long responseDelay;

    @BeforeEach void setup() throws Exception {
        requests = new AtomicInteger(); body = new AtomicReference<>(); id = new AtomicReference<>();
        variant = new AtomicReference<>(); minecraftVersion = new AtomicReference<>(); userAgent = new AtomicReference<>();
        responseCode = new AtomicInteger(200); response = new AtomicReference<>("{\"ok\":true,\"friends\":[]}");
        received = new CountDownLatch(1);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serverThreads = Executors.newCachedThreadPool(); server.setExecutor(serverThreads);
        server.createContext("/heartbeat", exchange -> {
            try (exchange) {
                requests.incrementAndGet();
                body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                id.set(exchange.getRequestHeaders().getFirst("x-bk-client-id"));
                variant.set(exchange.getRequestHeaders().getFirst("x-bk-client-variant"));
                minecraftVersion.set(exchange.getRequestHeaders().getFirst("x-bk-minecraft-version"));
                userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
                received.countDown();
                if (responseDelay > 0) try { Thread.sleep(responseDelay); } catch (InterruptedException e) { return; }
                byte[] bytes = response.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Location", "/redirected");
                exchange.sendResponseHeaders(responseCode.get(), bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start(); endpoint = URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/heartbeat");
    }
    @AfterEach void cleanup() { server.stop(0); serverThreads.shutdownNow(); }

    @Test void onlyAnonymousOnlineSessionAndRynekAreSent() throws Exception {
        try (var presence = new RynekPresence(endpoint, 1000)) {
            assertTrue(presence.sendHeartbeat());
            assertEquals("{}", body.get()); assertEquals("Rynek", variant.get()); assertEquals("Rynek", userAgent.get());
            assertNull(minecraftVersion.get()); assertTrue(id.get().matches("[0-9a-f]{64}"));
            String first = id.get(); assertTrue(presence.sendHeartbeat()); assertEquals(first, id.get());
            try (var otherSession = new RynekPresence(endpoint, 1000)) {
                assertTrue(otherSession.sendHeartbeat()); assertNotEquals(first, id.get());
            }
        }
    }
    @Test void startIsNonBlockingAndIdempotentAndCloseStopsRequests() throws Exception {
        var presence = new RynekPresence(endpoint, 1000);
        try {
            presence.start(); presence.start();
            assertTrue(received.await(2, TimeUnit.SECONDS));
            assertEquals(1, requests.get()); assertEquals(30, RynekPresence.INTERVAL_SECONDS);
        } finally { presence.close(); }
        assertFalse(presence.sendHeartbeat()); presence.start(); assertEquals(1, requests.get());
    }
    @Test void denialAndRedirectAreNotSuccessAndNextRequestRecovers() throws Exception {
        try (var presence = new RynekPresence(endpoint, 1000)) {
            for (int status : new int[]{403, 429, 500, 302}) { responseCode.set(status); assertFalse(presence.sendHeartbeat()); }
            assertEquals(4, requests.get());
            responseCode.set(200); assertTrue(presence.sendHeartbeat());
        }
    }
    @Test void invalidAndOversizedResponsesAreRejected() throws Exception {
        try (var presence = new RynekPresence(endpoint, 1000)) {
            for (String text : new String[]{"", "broken", "[]", "{\"ok\":\"true\"}", "{\"ok\":false}", "x".repeat(4097)}) {
                response.set(text); assertFalse(presence.sendHeartbeat());
            }
        }
    }
    @Test void timeoutIsBoundedAndCanRecover() throws Exception {
        try (var presence = new RynekPresence(endpoint, 100)) {
            responseDelay = 400;
            assertThrows(SocketTimeoutException.class, presence::sendHeartbeat);
            responseDelay = 0;
            assertTrue(presence.sendHeartbeat());
        }
    }
}
