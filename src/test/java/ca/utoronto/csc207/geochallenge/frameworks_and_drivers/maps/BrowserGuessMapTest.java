package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.maps;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BrowserGuessMapTest {
    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void selectionsAreRoundScopedAndRevealLocksTheScoredPoint() throws Exception {
        AtomicInteger selections = new AtomicInteger();
        try (BrowserGuessMap map = new BrowserGuessMap("browser-test-key", selections::incrementAndGet, 0)) {
            String origin = "http://" + map.page().getAuthority();
            map.startRound(1);
            assertTrue(state(map).get("target").isNull());
            String guess = "{\"round\":1,\"lat\":43.5,\"lng\":-79.4}";
            assertEquals(403, post(map, "https://other.example", guess));
            assertEquals(400, post(map, origin, "{\"round\":1,\"lat\":91,\"lng\":0}"));
            assertEquals(400, post(map, origin, "{}"));
            assertEquals(204, post(map, origin, guess));
            assertEquals(204, post(map, origin, "{\"round\":1,\"lat\":45,\"lng\":-75}"));
            assertEquals(45, map.reveal(new GeoPoint(32, -110)).getLatitude());
            assertEquals(32, state(map).get("target").get("latitude").asDouble());
            assertEquals(409, post(map, origin, guess));
            map.startRound(2);
            assertNull(map.guess());
            assertTrue(state(map).get("target").isNull());
            assertEquals(409, post(map, origin, guess));
            assertEquals(2, selections.get());
        }
    }

    private com.fasterxml.jackson.databind.JsonNode state(BrowserGuessMap map) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(map.page().resolve("state")).GET().build();
        return new ObjectMapper().readTree(client.send(request, HttpResponse.BodyHandlers.ofString()).body());
    }

    private int post(BrowserGuessMap map, String origin, String data) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(map.page().resolve("guess"))
                .header("Origin", origin).POST(HttpRequest.BodyPublishers.ofString(data)).build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
