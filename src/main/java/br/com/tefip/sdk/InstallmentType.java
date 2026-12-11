package br.com.tefip.sdk;

/** Who finances the installments of a card charge. */
public enum InstallmentType {
  SINGLE("single"),
  SELLER("seller"),
  BUYER("buyer");

  private final String wire;

  InstallmentType(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static InstallmentType fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
