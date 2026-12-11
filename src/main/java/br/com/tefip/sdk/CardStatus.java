package br.com.tefip.sdk;

/** The state of a queue card. */
public enum CardStatus {
  PENDING("pending"),
  EXECUTING("executing"),
  COMPLETED("completed"),
  REVERSED("reversed"),
  CANCELLED("cancelled");

  private final String wire;

  CardStatus(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static CardStatus fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
