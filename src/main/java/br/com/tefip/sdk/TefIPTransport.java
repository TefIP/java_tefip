package br.com.tefip.sdk;

import java.io.IOException;

/**
 * Sends one HTTP request to the terminal. The client uses {@code HttpURLConnection} by default, and
 * its own HTTP/1.1 exchange for charges, reversals and PATCH; a custom transport must keep the same
 * promises, because a charge or a reversal depends on them.
 *
 * <ul>
 *   <li>It sends the request at most once: no retry, no redirect, no connection reuse. This matters
 *       most when {@link TransportRequest#isMoneyCall()} is {@code true}.
 *   <li>{@link TransportRequest#getTimeout()} is the total time for the whole exchange, body
 *       included (only the headers for a streamed response). Without it, the transport waits
 *       without limit. When the time is up it aborts and throws {@link
 *       java.net.SocketTimeoutException}.
 *   <li>When the calling thread is interrupted, it aborts, keeps the interrupt flag set and throws
 *       {@link java.io.InterruptedIOException}.
 *   <li>Its exceptions never carry credentials: the SDK keeps only their class name.
 * </ul>
 */
public interface TefIPTransport {

  /**
   * Sends the request and returns the response.
   *
   * @param request the request to send
   * @return the status and the body; the caller closes it
   * @throws IOException when the exchange fails
   */
  TransportResponse send(TransportRequest request) throws IOException;
}
