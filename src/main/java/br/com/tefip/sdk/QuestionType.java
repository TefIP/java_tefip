package br.com.tefip.sdk;

/** The kind of answer a question asks for. */
public enum QuestionType {
  LIST("LIST"),
  BUTTON("BUTTON"),
  TEXT("TEXT"),
  PHONE("PHONE"),
  NUMBER("NUMBER"),
  CPF("CPF"),
  CNPJ("CNPJ"),
  CPF_OR_CNPJ("CPFORCNPJ"),
  EMAIL("EMAIL"),
  CEP("CEP"),
  DATE("DATE"),
  TIME("TIME"),
  MONEY("MONEY"),
  REGEX("REGEX");

  private final String wire;

  QuestionType(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static QuestionType fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
