package br.com.tefip.sdk;

/** How the last run of a queue card ended. */
public enum CardAttemptOutcome {
  IN_FLIGHT("inFlight"),
  SUCCEEDED("succeeded"),
  FAILED("failed"),
  INTERRUPTED("interrupted");

  private final String wire;

  CardAttemptOutcome(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static CardAttemptOutcome fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
