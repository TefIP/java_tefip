package br.com.tefip.sdk;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

/** The status and the body of one HTTP response. Closing it ends the exchange. */
public final class TransportResponse implements Closeable {

  private final int statusCode;
  private final InputStream body;

  /**
   * Creates a response.
   *
   * @param statusCode the HTTP status
   * @param body the body, read as it arrives; closed with the response
   */
  public TransportResponse(int statusCode, InputStream body) {
    if (body == null) {
      throw new IllegalArgumentException("body is required");
    }
    this.statusCode = statusCode;
    this.body = body;
  }

  public int getStatusCode() {
    return statusCode;
  }

  public InputStream getBody() {
    return body;
  }

  @Override
  public void close() throws IOException {
    body.close();
  }
}
