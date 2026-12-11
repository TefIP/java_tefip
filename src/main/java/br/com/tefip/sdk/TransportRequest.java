package br.com.tefip.sdk;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/** One HTTP request to the terminal. {@link #toString()} shows the method and the URL only. */
public final class TransportRequest {

  private final String method;
  private final String url;
  private final Map<String, String> headers;
  private final byte[] body;
  private final String contentType;
  private final Duration timeout;
  private final boolean streamingResponse;
  private final boolean moneyCall;

  TransportRequest(
      String method,
      String url,
      Map<String, String> headers,
      byte[] body,
      String contentType,
      Duration timeout,
      boolean streamingResponse,
      boolean moneyCall) {
    this.method = method;
    this.url = url;
    this.headers = headers;
    this.body = body;
    this.contentType = contentType;
    this.timeout = timeout;
    this.streamingResponse = streamingResponse;
    this.moneyCall = moneyCall;
  }

  public String getMethod() {
    return method;
  }

  public String getUrl() {
    return url;
  }

  /**
   * The request headers, {@code Authorization} included. Never log their values.
   *
   * @return the headers, which cannot be changed
   */
  public Map<String, String> getHeaders() {
    return headers;
  }

  /**
   * The body to send.
   *
   * @return a copy of the body, empty when the request has none
   */
  public Optional<byte[]> getBody() {
    return body == null ? Optional.<byte[]>empty() : Optional.of(body.clone());
  }

  public Optional<String> getContentType() {
    return Optional.ofNullable(contentType);
  }

  /**
   * The total time the exchange may take.
   *
   * @return the limit, empty to wait without limit
   */
  public Optional<Duration> getTimeout() {
    return Optional.ofNullable(timeout);
  }

  /**
   * Whether the response is a stream read as it arrives. The timeout then covers only the wait for
   * the headers, and closing the response must end the exchange.
   *
   * @return {@code true} for the log stream
   */
  public boolean isStreamingResponse() {
    return streamingResponse;
  }

  /**
   * Whether the request charges or reverses. Such a request must reach the terminal at most once:
   * never retry it, never follow a redirect and never resend it on a new connection.
   *
   * @return {@code true} for a charge or a reversal
   */
  public boolean isMoneyCall() {
    return moneyCall;
  }

  @Override
  public String toString() {
    return method + " " + url;
  }
}
