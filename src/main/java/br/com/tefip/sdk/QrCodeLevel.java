package br.com.tefip.sdk;

/** The error correction level of a printed QR code. */
public enum QrCodeLevel {
  LOW("L"),
  MEDIUM("M"),
  QUARTILE("Q"),
  HIGH("H");

  private final String wire;

  QrCodeLevel(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static QrCodeLevel fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
