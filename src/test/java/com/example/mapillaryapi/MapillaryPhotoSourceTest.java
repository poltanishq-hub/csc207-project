package com.example.mapillaryapi;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ca.utoronto.csc207.geochallenge.testing.OfflineRoundMap;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MapillaryPhotoSourceTest {
  private HttpServer server;
  private URI base;
  private MapillaryServiceImplementation service;
  private volatile String metadata;
  private final List<String> paths = new CopyOnWriteArrayList<>();
  private final ChallengeTarget target = ChallengeTarget.forDate(LocalDate.of(2026, 12, 4)).get(0);

  @BeforeEach
  void start() throws IOException {
    byte[] image = OfflineRoundMap.photo().image;
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    server.createContext(
        "/",
        exchange -> {
          String path = exchange.getRequestURI().getPath();
          paths.add(path);
          boolean thumbnail = path.startsWith("/thumb");
          boolean failed = path.equals("/thumb-failed");
          byte[] body =
              thumbnail
                  ? image
                  : metadata
                      .replace("{imageId}", path.substring(1))
                      .getBytes(StandardCharsets.UTF_8);
          exchange
              .getResponseHeaders()
              .set("Content-Type", thumbnail ? "image/png" : "application/json");
          try {
            exchange.sendResponseHeaders(failed ? 503 : 200, body.length);
            exchange.getResponseBody().write(body);
          } finally {
            exchange.close();
          }
        });
    server.start();
    service = new MapillaryServiceImplementation(base, "fixture");
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void usesFallbackThumbnailAndRealCaptureCoordinatesThenDropsStaleLocation() throws Exception {
    metadata =
        "{\"id\":\"{imageId}\",\"creator\":{\"username\":\"traveler\"},"
            + "\"geometry\":{\"coordinates\":[-79,43]},\"thumb_2048_url\":\""
            + base.resolve("thumb-failed")
            + "\",\"thumb_1024_url\":\""
            + base.resolve("thumb-ok")
            + "\"}";
    MapillaryPhotoSource source = new MapillaryPhotoSource(service);
    RoundPhotoSource.Photo photo = source.load(target);
    assertEquals("traveler · Mapillary · CC BY-SA", photo.credit);
    assertEquals(43, photo.position.getLatitude());
    assertEquals(-79, photo.position.getLongitude());
    assertEquals(8, ImageIO.read(new ByteArrayInputStream(photo.image)).getWidth());
    String originalPath = paths.get(0);
    assertTrue(originalPath.matches("/[0-9]+"));
    assertEquals(List.of(originalPath, "/thumb-failed", "/thumb-ok"), paths);
    metadata = "{\"data\":[]}";
    assertThrows(IOException.class, () -> source.load(target));
    assertEquals(originalPath, paths.get(3));
    assertNull(service.getImageLocation());
  }

  @Test
  void fixedTargetPrefersComputedGeometryAndRejectsWrongImageId() throws Exception {
    metadata =
        "{\"id\":\"123\",\"computed_geometry\":{\"coordinates\":[2,48]},"
            + "\"geometry\":{\"coordinates\":[0,0]},\"thumb_2048_url\":\""
            + base.resolve("thumb-ok")
            + "\"}";
    assertNotNull(service.getImage("123"));
    assertArrayEquals(new double[] {48, 2}, service.getImageLocation());
    assertThrows(IOException.class, () -> service.getImage("456"));
    assertNull(service.getImageLocation());
    assertEquals(List.of("/123", "/thumb-ok", "/456"), paths);
  }

  @Test
  void unusableLocationsAreSkippedAndFailedDownloadsNeverBecomeGuessTargets() throws Exception {
    metadata =
        "{\"data\":[{\"geometry\":{\"coordinates\":[181,43]},\"thumb_2048_url\":\""
            + base.resolve("thumb-ok")
            + "\"}]}";
    assertNull(service.getImage(0, 0));
    assertEquals(List.of("/images"), paths);
    metadata = metadata.replace("181,43", "-79,43").replace("thumb-ok", "thumb-failed");
    assertThrows(IOException.class, () -> service.getImage(0, 0));
    assertNull(service.getImageLocation());
    assertThrows(IllegalArgumentException.class, () -> service.getImage(91, 0));
  }
}
