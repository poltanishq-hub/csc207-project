package ca.utoronto.csc207.geochallenge.frameworksanddrivers.maps;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.interfaceadapters.GuessMap;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** A loopback page for Google's browser SDK. Only the current game can change its marker. */
public final class BrowserGuessMap implements GuessMap {
  private final ObjectMapper json = new ObjectMapper();
  private final HttpServer server;
  private final URI page;
  private final String origin;
  private final byte[] html;
  private final Runnable onSelection;
  private int round;
  private GeoPoint guess;
  private GeoPoint revealed;

  /**
   * Starts a loopback map server on the default game port and registers the selection callback.
   *
   * @param browserKey Google Maps JavaScript API key used by the map page
   * @param onSelection callback invoked when the player selects a guess
   * @throws IOException if the map page cannot be loaded or the loopback server cannot start
   */
  public BrowserGuessMap(String browserKey, Runnable onSelection) throws IOException {
    this(browserKey, onSelection, 8080);
  }

  BrowserGuessMap(String browserKey, Runnable onSelection, int port) throws IOException {
    this.onSelection = onSelection;
    try (InputStream resource = BrowserGuessMap.class.getResourceAsStream("/maps/guess.html")) {
      if (resource == null) {
        throw new IOException("Missing guess map page.");
      }
      html =
          new String(resource.readAllBytes(), StandardCharsets.UTF_8)
              .replace("BROWSER_API_KEY", URLEncoder.encode(browserKey, StandardCharsets.UTF_8))
              .getBytes(StandardCharsets.UTF_8);
    }
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
    origin = "http://localhost:" + server.getAddress().getPort();
    page = URI.create(origin + "/game/" + UUID.randomUUID() + "/");
    server.createContext(page.getPath(), this::handle);
    server.start();
  }

  /**
   * Returns the address of this browser map.
   *
   * @return the loopback map page
   */
  public URI page() {
    return page;
  }

  @Override
  public synchronized void startRound(int number) {
    round = number;
    guess = null;
    revealed = null;
  }

  @Override
  public synchronized GeoPoint guess() {
    return guess;
  }

  /** Atomically locks the marker and returns precisely the point shown on the reveal map. */
  public synchronized GeoPoint reveal(GeoPoint position) {
    revealed = position;
    return guess;
  }

  private synchronized ObjectNode state() {
    ObjectNode state = json.createObjectNode().put("round", round);
    state.set("guess", json.valueToTree(guess));
    state.set("target", json.valueToTree(revealed));
    return state;
  }

  private synchronized boolean select(int number, GeoPoint point) {
    if (number < 1 || number != round || revealed != null) {
      return false;
    }
    guess = point;
    onSelection.run();
    return true;
  }

  private void handle(HttpExchange exchange) throws IOException {
    try {
      String route = exchange.getRequestURI().getPath().substring(page.getPath().length());
      String method = exchange.getRequestMethod();
      if (!page.getAuthority().equals(exchange.getRequestHeaders().getFirst("Host"))) {
        exchange.sendResponseHeaders(403, -1);
      } else if (route.isEmpty() && "GET".equals(method)) {
        send(exchange, "text/html; charset=utf-8", html);
      } else if (route.equals("state") && "GET".equals(method)) {
        send(exchange, "application/json", json.writeValueAsBytes(state()));
      } else if (route.equals("guess") && "POST".equals(method)) {
        if (!origin.equals(exchange.getRequestHeaders().getFirst("Origin"))) {
          exchange.sendResponseHeaders(403, -1);
          return;
        }
        acceptGuess(exchange);
      } else {
        exchange.sendResponseHeaders(404, -1);
      }
    } finally {
      exchange.close();
    }
  }

  private void acceptGuess(HttpExchange exchange) throws IOException {
    byte[] body = exchange.getRequestBody().readNBytes(513);
    if (body.length > 512) {
      exchange.sendResponseHeaders(413, -1);
      return;
    }
    final GeoPoint point;
    final int number;
    try {
      JsonNode input = json.readTree(body);
      if (input == null
          || !input.path("round").isInt()
          || !input.path("lat").isNumber()
          || !input.path("lng").isNumber()) {
        throw new IllegalArgumentException();
      }
      number = input.get("round").intValue();
      point = new GeoPoint(input.get("lat").doubleValue(), input.get("lng").doubleValue());
    } catch (IOException | IllegalArgumentException invalid) {
      exchange.sendResponseHeaders(400, -1);
      return;
    }
    exchange.sendResponseHeaders(select(number, point) ? 204 : 409, -1);
  }

  private static void send(HttpExchange exchange, String type, byte[] bytes) throws IOException {
    exchange.getResponseHeaders().set("Content-Type", type);
    exchange.getResponseHeaders().set("Cache-Control", "no-store");
    exchange.getResponseHeaders().set("Referrer-Policy", "strict-origin");
    exchange.sendResponseHeaders(200, bytes.length);
    exchange.getResponseBody().write(bytes);
  }

  @Override
  public void close() {
    server.stop(0);
  }
}
