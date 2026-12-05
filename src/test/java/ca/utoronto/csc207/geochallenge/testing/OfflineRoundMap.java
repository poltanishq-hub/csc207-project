package ca.utoronto.csc207.geochallenge.testing;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.interfaceadapters.GuessMap;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.sun.net.httpserver.HttpServer;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;

/** Local HTML supplies the same readiness signal as the Google page. No API keys are needed. */
public final class OfflineRoundMap implements GuessMap {
  public static final GeoPoint POSITION = new GeoPoint(43, -79);
  private final HttpServer server;
  private final Runnable selectionChanged;
  private volatile boolean available = true;
  private GeoPoint guess;
  private boolean closed;

  /** Starts a loopback map fixture with the supplied selection callback. */
  public OfflineRoundMap(Runnable selectionChanged) throws IOException {
    this.selectionChanged = selectionChanged;
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          String title = available ? "Guess map ready" : "Guess map unavailable";
          byte[] page =
              ("<html><head><title>Loading</title></head><body onload=\"document.title='"
                      + title
                      + "'\">Local test map</body></html>")
                  .getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
          exchange.getResponseHeaders().set("Cache-Control", "no-store");
          try {
            exchange.sendResponseHeaders(200, page.length);
            exchange.getResponseBody().write(page);
          } finally {
            exchange.close();
          }
        });
    server.start();
  }

  public void setAvailable(boolean available) {
    this.available = available;
  }

  /** Simulates the map provider reporting the player's marker selection. Called on the EDT. */
  public void select(GeoPoint point) {
    guess = point;
    selectionChanged.run();
  }

  @Override
  public URI page() {
    return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
  }

  @Override
  public void startRound(int round) {
    guess = null;
  }

  @Override
  public GeoPoint guess() {
    return guess;
  }

  @Override
  public GeoPoint reveal(GeoPoint target) {
    return guess;
  }

  @Override
  public synchronized void close() {
    if (!closed) {
      server.stop(0);
      closed = true;
    }
  }

  /** Creates an offline photo fixture for a round. */
  public static RoundPhotoSource.Photo photo() throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", bytes);
    return new RoundPhotoSource.Photo(bytes.toByteArray(), POSITION);
  }
}
