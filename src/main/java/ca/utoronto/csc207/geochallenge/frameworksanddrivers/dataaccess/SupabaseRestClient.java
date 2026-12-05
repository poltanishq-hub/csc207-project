package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpResponseData;
import ca.utoronto.csc207.geochallenge.frameworksanddrivers.api.HttpTransport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/**
 * Shared PostgREST HTTP client helper for Supabase data-access repositories.
 *
 * <p>Attaches the project's publishable key and the current player's in-memory JWT access token,
 * and translates transport failures into safe {@link DataAccessException} instances.
 */
public final class SupabaseRestClient {
  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

  private final SupabaseConfiguration configuration;
  private final HttpTransport httpTransport;
  private final SupabaseSessionStore sessionStore;
  private final ObjectMapper objectMapper;

  /** Creates an authenticated REST client with the default JSON mapper. */
  public SupabaseRestClient(
      SupabaseConfiguration configuration,
      HttpTransport httpTransport,
      SupabaseSessionStore sessionStore) {
    this(configuration, httpTransport, sessionStore, new ObjectMapper());
  }

  /** Creates an authenticated REST client with the supplied transport and JSON mapper. */
  public SupabaseRestClient(
      SupabaseConfiguration configuration,
      HttpTransport httpTransport,
      SupabaseSessionStore sessionStore,
      ObjectMapper objectMapper) {
    this.configuration = Objects.requireNonNull(configuration, "Configuration is required.");
    this.httpTransport = Objects.requireNonNull(httpTransport, "HTTP transport is required.");
    this.sessionStore = Objects.requireNonNull(sessionStore, "Session store is required.");
    this.objectMapper = Objects.requireNonNull(objectMapper, "Object mapper is required.");
  }

  /** Sends an authenticated GET request to the given path and query. */
  public HttpResponseData get(String pathAndQuery) {
    HttpRequest request = authenticatedBuilder(pathAndQuery).GET().build();
    return send(request);
  }

  /** Posts a JSON body with an optional PostgREST response preference. */
  public HttpResponseData post(String pathAndQuery, String jsonBody, String preferHeader) {
    HttpRequest.Builder builder =
        authenticatedBuilder(pathAndQuery).header("Content-Type", "application/json");
    if (preferHeader != null && !preferHeader.isEmpty()) {
      builder.header("Prefer", preferHeader);
    }
    HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody)).build();
    return send(request);
  }

  /** Deletes the rows matching the supplied path and query. */
  public HttpResponseData delete(String pathAndQuery) {
    HttpRequest request = authenticatedBuilder(pathAndQuery).DELETE().build();
    return send(request);
  }

  /** Parses the response body as a JSON tree. */
  public JsonNode readTree(String body) {
    try {
      return objectMapper.readTree(body);
    } catch (IOException exception) {
      throw new DataAccessException("Received an invalid response from the server.", exception);
    }
  }

  /** Returns the mapper used to construct and read REST payloads. */
  public ObjectMapper objectMapper() {
    return objectMapper;
  }

  /** Returns whether the response has a successful HTTP status. */
  public static boolean isSuccess(HttpResponseData response) {
    return response.getStatusCode() >= 200 && response.getStatusCode() < 300;
  }

  /** Encodes a value for use in a REST query parameter. */
  public static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private HttpRequest.Builder authenticatedBuilder(String pathAndQuery) {
    String accessToken =
        sessionStore
            .getAccessToken()
            .orElseThrow(() -> new DataAccessException("You must be signed in to access data."));

    return HttpRequest.newBuilder(configuration.endpoint(pathAndQuery))
        .timeout(REQUEST_TIMEOUT)
        .header("apikey", configuration.getPublishableKey())
        .header("Authorization", "Bearer " + accessToken)
        .header("Accept", "application/json");
  }

  private HttpResponseData send(HttpRequest request) {
    try {
      return httpTransport.send(request);
    } catch (IOException exception) {
      throw new DataAccessException(
          "Unable to reach the server. Please check your connection.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new DataAccessException("The request was interrupted.", exception);
    }
  }
}
