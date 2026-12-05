package ca.utoronto.csc207.geochallenge.frameworksanddrivers.api;

import java.io.IOException;
import java.net.http.HttpRequest;

/** Small HTTP seam that allows outer-layer gateways to be tested without network access. */
public interface HttpTransport {
  /**
   * Sends the HTTP request and returns its status code and response body.
   *
   * @param request HTTP request to execute
   * @return the server's HTTP status and response body
   * @throws IOException if sending the request or reading the response fails
   * @throws InterruptedException if the request is interrupted
   */
  HttpResponseData send(HttpRequest request) throws IOException, InterruptedException;
}
