package br.com.tefip.sdk;

/** How a payment card of the queue is paid, sent as {@code tPag}. */
public enum CardPaymentType {
  CREDIT("03"),
  DEBIT("04"),
  VOUCHER_FOOD("10"),
  VOUCHER_MEAL("11"),
  VOUCHER_FUEL("13"),
  PIX("17");

  private final String wire;

  CardPaymentType(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static CardPaymentType fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
