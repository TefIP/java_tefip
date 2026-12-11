package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/** A discount or an addition on the whole sale. */
public final class SaleAdjustment {

  private final String id;
  private final BigDecimal value;
  private final String description;
  private final String additionalInfo;

  private SaleAdjustment(String id, BigDecimal value, String description, String additionalInfo) {
    this.id = id;
    this.value = value;
    this.description = description;
    this.additionalInfo = additionalInfo;
  }

  /**
   * Starts an adjustment.
   *
   * @param id the adjustment id; it cannot be {@code clear} nor hold spaces, accents, {@code /},
   *     {@code ?}, {@code #} or {@code %}
   * @param value the amount
   * @return the builder
   */
  public static Builder builder(String id, BigDecimal value) {
    return new Builder(id, value);
  }

  static SaleAdjustment read(JsonFields json) {
    return new SaleAdjustment(
        json.text("id"),
        json.number("value"),
        json.optionalText("description"),
        json.optionalText("additionalInfo"));
  }

  public String getId() {
    return id;
  }

  public BigDecimal getValue() {
    return value;
  }

  public Optional<String> getDescription() {
    return Optional.ofNullable(description);
  }

  public Optional<String> getAdditionalInfo() {
    return Optional.ofNullable(additionalInfo);
  }

  void write(JsonWriter json) {
    json.string("id", id)
        .optionalString("description", description)
        .number("value", value)
        .optionalString("additionalInfo", additionalInfo);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SaleAdjustment
        && Arrays.equals(values(), ((SaleAdjustment) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SaleAdjustment")
        .add("id", id)
        .add("value", value)
        .add("description", description)
        .add("additionalInfo", additionalInfo)
        .toString();
  }

  private Object[] values() {
    return new Object[] {id, value, description, additionalInfo};
  }

  /** Builds a {@link SaleAdjustment}. */
  public static final class Builder {

    private final String id;
    private final BigDecimal value;
    private String description;
    private String additionalInfo;

    private Builder(String id, BigDecimal value) {
      this.id = Check.text(id, "id");
      this.value = Check.required(value, "value");
    }

    public Builder description(String text) {
      description = text;
      return this;
    }

    public Builder additionalInfo(String text) {
      additionalInfo = text;
      return this;
    }

    public SaleAdjustment build() {
      return new SaleAdjustment(id, value, description, additionalInfo);
    }
  }
}
