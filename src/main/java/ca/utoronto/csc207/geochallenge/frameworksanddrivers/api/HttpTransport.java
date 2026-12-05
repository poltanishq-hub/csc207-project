package ca.utoronto.csc207.geochallenge.frameworksanddrivers.api;

import java.io.IOException;
import java.net.http.HttpRequest;

/** Small HTTP seam that allows outer-layer gateways to be tested without network access. */
public interface HttpTransport {
  /** Sends the HTTP request and returns its status code and response body. */
  HttpResponseData send(HttpRequest request) throws IOException, InterruptedException;
}
