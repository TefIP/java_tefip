package br.com.tefip.sdk;

/** The type of a payment shown on the sale screen, sent as {@code tPag}. */
public enum SalePaymentType {
  MONEY("01"),
  CREDIT("03"),
  DEBIT("04"),
  GIFT("05"),
  VOUCHER_FOOD("10"),
  VOUCHER_MEAL("11"),
  VOUCHER_FUEL("13"),
  PIX("17"),
  UNKNOWN("99");

  private final String wire;

  SalePaymentType(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static SalePaymentType fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
