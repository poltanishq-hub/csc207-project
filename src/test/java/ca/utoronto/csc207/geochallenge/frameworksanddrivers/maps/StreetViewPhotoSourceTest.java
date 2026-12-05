package ca.utoronto.csc207.geochallenge.frameworksanddrivers.maps;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StreetViewPhotoSourceTest {
  private final ChallengeTarget target = ChallengeTarget.forDate(LocalDate.of(2026, 12, 4)).get(0);
  private final AtomicReference<String> metadata = new AtomicReference<>();
  private final AtomicReference<String> imageQuery = new AtomicReference<>();
  private final AtomicInteger imageStatus = new AtomicInteger(200);
  private HttpServer server;
  private StreetViewPhotoSource photos;

  @BeforeEach
  void serveFixture() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/streetview",
        exchange -> {
          boolean lookup = exchange.getRequestURI().getPath().endsWith("/metadata");
          byte[] bytes =
              lookup ? metadata.get().getBytes(StandardCharsets.UTF_8) : new byte[] {1, 2, 3};
          if (!lookup) {
            imageQuery.set(exchange.getRequestURI().getRawQuery());
          }
          exchange.sendResponseHeaders(lookup ? 200 : imageStatus.get(), bytes.length);
          exchange.getResponseBody().write(bytes);
          exchange.close();
        });
    server.start();
    photos =
        new StreetViewPhotoSource(
            HttpClient.newHttpClient(),
            "private-test-key",
            URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/streetview"));
  }

  @AfterEach
  void close() {
    server.stop(0);
  }

  @Test
  void requestsTheResolvedPanoramaAndScoresAgainstItsActualCoordinates() throws Exception {
    metadata.set(
        "{\"status\":\"OK\",\"pano_id\":\"a/b\",\"location\":{\"lat\":12.3,\"lng\":-45.6}}");
    RoundPhotoSource.Photo photo = photos.load(target);
    assertArrayEquals(new byte[] {1, 2, 3}, photo.image);
    assertTrue(imageQuery.get().contains("pano=a%2Fb"));
    assertEquals(12.3, photo.position.getLatitude());
    assertEquals(-45.6, photo.position.getLongitude());
  }

  @Test
  void missingImageryOrCoordinatesNeverProducesAnImageRequest() {
    for (String missing :
        new String[] {
          "{\"status\":\"ZERO_RESULTS\"}", "{\"status\":\"OK\",\"pano_id\":\"a\",\"location\":{}}"
        }) {
      metadata.set(missing);
      assertThrows(IOException.class, () -> photos.load(target));
      assertNull(imageQuery.get());
    }
  }

  @Test
  void providerFailureDoesNotExposeTheKey() {
    metadata.set("{\"status\":\"OK\",\"pano_id\":\"a\",\"location\":{\"lat\":1,\"lng\":2}}");
    imageStatus.set(403);
    IOException denied = assertThrows(IOException.class, () -> photos.load(target));
    assertFalse(denied.getMessage().contains("private-test-key"));
  }
}
