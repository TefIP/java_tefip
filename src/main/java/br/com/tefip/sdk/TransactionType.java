package br.com.tefip.sdk;

/** How a charge is paid, sent as {@code tPag}. */
public enum TransactionType {
  MONEY("01"),
  CREDIT("03"),
  DEBIT("04"),
  VOUCHER_FOOD("10"),
  VOUCHER_MEAL("11"),
  VOUCHER_FUEL("13"),
  PIX("17");

  private final String wire;

  TransactionType(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static TransactionType fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
