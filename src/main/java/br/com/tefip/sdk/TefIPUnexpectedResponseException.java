package br.com.tefip.sdk;

/**
 * The terminal answered with success, but the body could not be read: not JSON, a missing field, a
 * wrong type or a value the SDK does not know.
 */
public final class TefIPUnexpectedResponseException extends TefIPException {

  private static final long serialVersionUID = 1L;

  TefIPUnexpectedResponseException(String message, boolean outcomeUnknown) {
    super("Unexpected response from the terminal: " + message, outcomeUnknown);
  }
}
