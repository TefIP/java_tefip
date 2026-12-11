package br.com.tefip.sdk;

/** Who started a charge or a reversal: a request to the API or the operator on the terminal. */
public enum TransactionOrigin {
  API("api"),
  TERMINAL("terminal");

  private final String wire;

  TransactionOrigin(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static TransactionOrigin fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
