package br.com.tefip.sdk;

/** The kind of a queue card. */
public enum CardType {
  PAYMENT("payment"),
  REVERSAL("reversal"),
  PRINT_TEXT("print_text"),
  PRINT_IMAGE("print_image"),
  PRINT_XML("print_xml"),
  PRINT_ACBR("print_acbr"),
  ASK("ask"),
  ASK_FORM("ask_form"),
  NOTIFICATION("notification"),
  DISPLAY_TEXT("display_text"),
  DISPLAY_IMAGE("display_image");

  private final String wire;

  CardType(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static CardType fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
