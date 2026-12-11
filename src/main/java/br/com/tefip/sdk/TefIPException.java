package br.com.tefip.sdk;

/** Base of every exception the SDK throws on purpose. */
public abstract class TefIPException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final boolean outcomeUnknown;

  TefIPException(String message, boolean outcomeUnknown) {
    super(message);
    this.outcomeUnknown = outcomeUnknown;
  }

  /**
   * Whether a charge or reversal may have run on the terminal. When {@code true}, never charge
   * again: read the transaction back by its reference id first. Always {@code false} for any other
   * call.
   *
   * @return {@code true} when the result of a charge or reversal is not known
   */
  public boolean isOutcomeUnknown() {
    return outcomeUnknown;
  }
}
