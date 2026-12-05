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

  /**
   * Creates an authenticated REST client with the default JSON mapper.
   *
   * @param configuration Supabase project endpoint and publishable key
   * @param httpTransport transport used to send requests to the provider
   * @param sessionStore in-memory token store shared with authenticated requests
   */
  public SupabaseRestClient(
      SupabaseConfiguration configuration,
      HttpTransport httpTransport,
      SupabaseSessionStore sessionStore) {
    this(configuration, httpTransport, sessionStore, new ObjectMapper());
  }

  /**
   * Creates an authenticated REST client with the supplied transport and JSON mapper.
   *
   * @param configuration Supabase project endpoint and publishable key
   * @param httpTransport transport used to send requests to the provider
   * @param sessionStore in-memory token store shared with authenticated requests
   * @param objectMapper JSON mapper shared by the REST client's readers and writers
   */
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

  /**
   * Sends an authenticated GET request to the given path and query.
   *
   * @param pathAndQuery endpoint path relative to the project URL, including any query parameters
   * @return the server's status code and response body
   */
  public HttpResponseData get(String pathAndQuery) {
    HttpRequest request = authenticatedBuilder(pathAndQuery).GET().build();
    return send(request);
  }

  /**
   * Posts a JSON body with an optional PostgREST response preference.
   *
   * @param pathAndQuery endpoint path relative to the project URL, including any query parameters
   * @param jsonBody JSON payload to send to PostgREST
   * @param preferHeader optional value for the PostgREST {@code Prefer} header
   * @return the server's status code and response body
   */
  public HttpResponseData post(String pathAndQuery, String jsonBody, String preferHeader) {
    HttpRequest.Builder builder =
        authenticatedBuilder(pathAndQuery).header("Content-Type", "application/json");
    if (preferHeader != null && !preferHeader.isEmpty()) {
      builder.header("Prefer", preferHeader);
    }
    HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody)).build();
    return send(request);
  }

  /**
   * Updates the matching rows and requests their new representation.
   *
   * @param pathAndQuery relative endpoint and row filters
   * @param jsonBody JSON fields to update
   * @return the server’s response with the affected rows
   */
  public HttpResponseData patch(String pathAndQuery, String jsonBody) {
    return send(
        authenticatedBuilder(pathAndQuery)
            .header("Content-Type", "application/json")
            .header("Prefer", "return=representation")
            .method("PATCH", HttpRequest.BodyPublishers.ofString(jsonBody))
            .build());
  }

  /**
   * Deletes matching rows and requests their representation.
   *
   * @param pathAndQuery relative endpoint and row filters
   * @return the server’s response with the affected rows
   */
  public HttpResponseData deleteReturning(String pathAndQuery) {
    return send(
        authenticatedBuilder(pathAndQuery)
            .header("Prefer", "return=representation")
            .DELETE()
            .build());
  }

  /**
   * Deletes the rows matching the supplied path and query.
   *
   * @param pathAndQuery endpoint path relative to the project URL, including any query parameters
   * @return the server's status code and response body
   */
  public HttpResponseData delete(String pathAndQuery) {
    HttpRequest request = authenticatedBuilder(pathAndQuery).DELETE().build();
    return send(request);
  }

  /**
   * Parses the response body as a JSON tree.
   *
   * @param body HTTP response body
   * @return the parsed JSON response
   */
  public JsonNode readTree(String body) {
    try {
      return objectMapper.readTree(body);
    } catch (IOException exception) {
      throw new DataAccessException("Received an invalid response from the server.", exception);
    }
  }

  /**
   * Returns the mapper used to construct and read REST payloads.
   *
   * @return the JSON mapper used by this client
   */
  public ObjectMapper objectMapper() {
    return objectMapper;
  }

  /**
   * Returns whether the response has a successful HTTP status.
   *
   * @param response HTTP response whose status code is checked
   * @return whether the HTTP status code is in the 200–299 range
   */
  public static boolean isSuccess(HttpResponseData response) {
    return response.getStatusCode() >= 200 && response.getStatusCode() < 300;
  }

  /**
   * Encodes a value for use in a REST query parameter.
   *
   * @param value text to encode as a query parameter
   * @return the UTF-8 form-encoded parameter value
   */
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
