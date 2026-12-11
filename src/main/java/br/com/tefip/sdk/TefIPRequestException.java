package br.com.tefip.sdk;

/**
 * The terminal answered with an error status, or the exchange with it failed. The message is the
 * terminal's own text when it sent one; it never holds the password or the request data.
 */
public final class TefIPRequestException extends TefIPException {

  /** The status of an exchange that got no HTTP status from the terminal. */
  public static final int NO_STATUS = -1;

  private static final long serialVersionUID = 1L;

  private final int statusCode;
  private final String responseBody;
  private final boolean terminalBusy;

  TefIPRequestException(
      String message,
      int statusCode,
      String responseBody,
      boolean outcomeUnknown,
      boolean terminalBusy) {
    super(message, outcomeUnknown);
    this.statusCode = statusCode;
    this.responseBody = responseBody;
    this.terminalBusy = terminalBusy;
  }

  static TefIPRequestException withoutStatus(String message, boolean outcomeUnknown) {
    return new TefIPRequestException(message, NO_STATUS, "", outcomeUnknown, false);
  }

  /**
   * The HTTP status the terminal answered with.
   *
   * @return the status, or {@link #NO_STATUS} when the exchange failed before a status arrived
   */
  public int getStatusCode() {
    return statusCode;
  }

  /**
   * The error body the terminal sent, as text. It may hold the terminal's own text: review it
   * before logging.
   *
   * @return the body, empty when there was none
   */
  public String getResponseBody() {
    return responseBody;
  }

  /**
   * Whether the terminal refused the call because it is running another operation. The request did
   * not run: it can be sent again later.
   *
   * @return {@code true} for the terminal's own busy answer (HTTP 503 with its busy body)
   */
  public boolean isTerminalBusy() {
    return terminalBusy;
  }
}
