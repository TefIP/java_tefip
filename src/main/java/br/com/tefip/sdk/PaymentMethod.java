package br.com.tefip.sdk;

/** The payment method of a stored transaction. */
public enum PaymentMethod {
  CREDIT("credit"),
  DEBIT("debit"),
  PIX("pix"),
  MONEY("money"),
  VOUCHER_FOOD("voucherFood"),
  VOUCHER_MEAL("voucherMeal"),
  VOUCHER_FUEL("voucherFuel"),
  GIFT("gift"),
  VERO_WALLET("veroWallet"),
  UNKNOWN("unknown"),
  ADM("adm"),
  CANCEL("cancel"),
  CANCEL_DIGITAL_WALLET("cancelDigitalWallet");

  private final String wire;

  PaymentMethod(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static PaymentMethod fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
