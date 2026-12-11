package br.com.tefip.sdk;

/** The state of a stored transaction. */
public enum TransactionStatus {
  PENDING("pending"),
  PAID("paid"),
  CANCELLED("cancelled"),
  UNKNOWN("unknown");

  private final String wire;

  TransactionStatus(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static TransactionStatus fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
