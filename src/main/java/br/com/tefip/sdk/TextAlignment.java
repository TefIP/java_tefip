package br.com.tefip.sdk;

/** The alignment of a printed or displayed text. */
public enum TextAlignment {
  LEFT("0"),
  CENTER("1"),
  RIGHT("2");

  private final String wire;

  TextAlignment(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static TextAlignment fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
