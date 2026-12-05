package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

import java.net.URI;
import java.util.Objects;

/** Immutable public-client configuration for the shared Supabase project. */
public final class SupabaseConfiguration {
  private final URI projectUri;
  private final String publishableKey;

  /**
   * Stores the project's endpoint and public API key for outgoing requests.
   *
   * @param projectUrl HTTPS base URL of the Supabase project
   * @param publishableKey public API key sent with requests to the project
   */
  public SupabaseConfiguration(String projectUrl, String publishableKey) {
    if (projectUrl == null || projectUrl.trim().isEmpty()) {
      throw new IllegalArgumentException("SUPABASE_URL is required.");
    }
    if (publishableKey == null || publishableKey.trim().isEmpty()) {
      throw new IllegalArgumentException("SUPABASE_PUBLISHABLE_KEY is required.");
    }

    URI parsedUri = URI.create(projectUrl.trim());
    if (!"https".equalsIgnoreCase(parsedUri.getScheme()) || parsedUri.getHost() == null) {
      throw new IllegalArgumentException("SUPABASE_URL must be an HTTPS project URL.");
    }
    this.projectUri = URI.create(ensureTrailingSlash(parsedUri.toString()));
    this.publishableKey = publishableKey.trim();
  }

  /**
   * Reads local launch configuration; .env loading remains an outer application concern.
   *
   * @return configuration built from the project URL and publishable key in the environment
   */
  public static SupabaseConfiguration fromEnvironment() {
    return new SupabaseConfiguration(
        System.getenv("SUPABASE_URL"), System.getenv("SUPABASE_PUBLISHABLE_KEY"));
  }

  private static String ensureTrailingSlash(String value) {
    return value.endsWith("/") ? value : value + "/";
  }

  /**
   * Returns the project uri.
   *
   * @return HTTPS base URI of the Supabase project
   */
  public URI getProjectUri() {
    return projectUri;
  }

  /**
   * Returns the publishable key.
   *
   * @return public API key used for Supabase requests
   */
  public String getPublishableKey() {
    return publishableKey;
  }

  /**
   * Resolves a provider-relative endpoint without exposing config details to use cases.
   *
   * @param pathAndQuery endpoint path relative to the project URL, including any query parameters
   * @return the resolved URI for the requested endpoint
   */
  public URI endpoint(String pathAndQuery) {
    return projectUri.resolve(Objects.requireNonNull(pathAndQuery, "Endpoint is required."));
  }
}
