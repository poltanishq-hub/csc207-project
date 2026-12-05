package ca.utoronto.csc207.geochallenge.frameworksanddrivers.maps;

import ca.utoronto.csc207.geochallenge.entities.GeoPoint;
import ca.utoronto.csc207.geochallenge.usecases.challenge.ChallengeTarget;
import ca.utoronto.csc207.geochallenge.usecases.challenge.RoundPhotoSource;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Resolves an outdoor panorama, then requests that exact panorama for the current round. */
public final class StreetViewPhotoSource implements RoundPhotoSource {
  private final HttpClient client;
  private final URI endpoint;
  private final String key;
  private final ObjectMapper json = new ObjectMapper();

  /**
   * Creates a photo source for Google's Street View endpoint.
   *
   * @param client HTTP client used to retrieve street imagery
   * @param key Google Street View Static API key for image and metadata requests
   */
  public StreetViewPhotoSource(HttpClient client, String key) {
    this(client, key, URI.create("https://maps.googleapis.com/maps/api/streetview"));
  }

  StreetViewPhotoSource(HttpClient client, String key, URI endpoint) {
    this.client = client;
    this.key = URLEncoder.encode(key, StandardCharsets.UTF_8);
    this.endpoint = endpoint;
  }

  @Override
  public Photo load(ChallengeTarget target) throws IOException, InterruptedException {
    GeoPoint point = target.searchPoint;
    String query =
        "location="
            + point.getLatitude()
            + ","
            + point.getLongitude()
            + "&radius=100&source=outdoor";
    JsonNode meta = json.readTree(get("/metadata?" + query));
    if (meta == null || !"OK".equals(meta.path("status").asText())) {
      throw new IOException("Street View could not resolve this target.");
    }
    JsonNode location = meta.path("location");
    String pano = meta.path("pano_id").asText("");
    if (pano.isBlank() || !location.path("lat").isNumber() || !location.path("lng").isNumber()) {
      throw new IOException("Incomplete panorama metadata.");
    }
    GeoPoint actual = new GeoPoint(location.get("lat").asDouble(), location.get("lng").asDouble());
    byte[] image =
        get(
            "?size=640x480&return_error_code=true&pano="
                + URLEncoder.encode(pano, StandardCharsets.UTF_8));
    return new Photo(image, actual);
  }

  private byte[] get(String path) throws IOException, InterruptedException {
    URI uri = URI.create(endpoint + path + "&key=" + key);
    HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).GET().build();
    HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
    if (response.statusCode() != 200) {
      throw new IOException("Street View returned HTTP " + response.statusCode());
    }
    return response.body();
  }
}
