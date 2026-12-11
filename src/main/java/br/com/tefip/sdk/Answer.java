package br.com.tefip.sdk;

import java.util.Arrays;

/** The operator's answer to one question. */
public final class Answer {

  private final long id;
  private final String value;
  private final String displayValue;

  private Answer(long id, String value, String displayValue) {
    this.id = id;
    this.value = value;
    this.displayValue = displayValue;
  }

  static Answer read(JsonFields json) {
    String value = json.text("value");
    String displayValue = json.optionalText("displayValue");
    return new Answer(json.integer("id"), value, displayValue == null ? value : displayValue);
  }

  public long getId() {
    return id;
  }

  public String getValue() {
    return value;
  }

  /**
   * The answer as shown to the operator, such as the name of the chosen option.
   *
   * @return the text shown, or the value when the terminal sent none
   */
  public String getDisplayValue() {
    return displayValue;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Answer && Arrays.equals(values(), ((Answer) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("Answer")
        .add("id", id)
        .add("value", value)
        .add("displayValue", displayValue)
        .toString();
  }

  private Object[] values() {
    return new Object[] {id, value, displayValue};
  }
}
