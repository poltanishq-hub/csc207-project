package ca.utoronto.csc207.geochallenge.frameworksanddrivers.api;

import java.util.Objects;

/** Minimal HTTP response data required by the Supabase data-access adapters. */
public final class HttpResponseData {
  private final int statusCode;
  private final String body;

  /**
   * Stores the HTTP status and response body returned by the transport.
   *
   * @param statusCode HTTP status code returned by the server
   * @param body HTTP response body
   */
  public HttpResponseData(int statusCode, String body) {
    this.statusCode = statusCode;
    this.body = Objects.requireNonNull(body, "Response body is required.");
  }

  /**
   * Returns the status code.
   *
   * @return HTTP status code
   */
  public int getStatusCode() {
    return statusCode;
  }

  /**
   * Returns the body.
   *
   * @return HTTP response body
   */
  public String getBody() {
    return body;
  }
}
