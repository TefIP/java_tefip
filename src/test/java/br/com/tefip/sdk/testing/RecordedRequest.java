package br.com.tefip.sdk.testing;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class RecordedRequest {

  private final String method;
  private final String target;
  private final Map<String, String> headers;
  private final byte[] body;
  private final int clientPort;

  RecordedRequest(
      String method, String target, Map<String, String> headers, byte[] body, int clientPort) {
    this.method = method;
    this.target = target;
    this.headers = headers;
    this.body = body;
    this.clientPort = clientPort;
  }

  public String method() {
    return method;
  }

  public String target() {
    return target;
  }

  public String header(String name) {
    return headers.get(name.toLowerCase(java.util.Locale.ROOT));
  }

  public byte[] body() {
    return body.clone();
  }

  public String bodyText() {
    return new String(body, StandardCharsets.UTF_8);
  }

  public int clientPort() {
    return clientPort;
  }
}
