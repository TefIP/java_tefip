package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/** A payment shown on the sale screen. It records a payment; it charges nothing. */
public final class SalePayment {

  private final String id;
  private final BigDecimal value;
  private final SalePaymentType type;
  private final String description;
  private final String additionalInfo;

  private SalePayment(
      String id,
      BigDecimal value,
      SalePaymentType type,
      String description,
      String additionalInfo) {
    this.id = id;
    this.value = value;
    this.type = type;
    this.description = description;
    this.additionalInfo = additionalInfo;
  }

  /**
   * Starts a payment of type {@link SalePaymentType#UNKNOWN}.
   *
   * @param id the payment id; it cannot be {@code clear} nor hold spaces, accents, {@code /},
   *     {@code ?}, {@code #} or {@code %}
   * @param value the amount paid
   * @return the builder
   */
  public static Builder builder(String id, BigDecimal value) {
    return new Builder(id, value);
  }

  static SalePayment read(JsonFields json) {
    return new SalePayment(
        json.text("id"),
        json.number("value"),
        json.choice("tPag", SalePaymentType::fromWire),
        json.optionalText("description"),
        json.optionalText("additionalInfo"));
  }

  public String getId() {
    return id;
  }

  public BigDecimal getValue() {
    return value;
  }

  public SalePaymentType getType() {
    return type;
  }

  public Optional<String> getDescription() {
    return Optional.ofNullable(description);
  }

  public Optional<String> getAdditionalInfo() {
    return Optional.ofNullable(additionalInfo);
  }

  void write(JsonWriter json) {
    json.string("id", id)
        .string("tPag", type.wire())
        .optionalString("description", description)
        .number("value", value)
        .optionalString("additionalInfo", additionalInfo);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SalePayment && Arrays.equals(values(), ((SalePayment) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SalePayment")
        .add("id", id)
        .add("value", value)
        .add("type", type)
        .add("description", description)
        .add("additionalInfo", additionalInfo)
        .toString();
  }

  private Object[] values() {
    return new Object[] {id, value, type, description, additionalInfo};
  }

  /** Builds a {@link SalePayment}. */
  public static final class Builder {

    private final String id;
    private final BigDecimal value;
    private SalePaymentType type = SalePaymentType.UNKNOWN;
    private String description;
    private String additionalInfo;

    private Builder(String id, BigDecimal value) {
      this.id = Check.text(id, "id");
      this.value = Check.required(value, "value");
    }

    public Builder type(SalePaymentType paymentType) {
      type = Check.required(paymentType, "type");
      return this;
    }

    public Builder description(String text) {
      description = text;
      return this;
    }

    public Builder additionalInfo(String text) {
      additionalInfo = text;
      return this;
    }

    public SalePayment build() {
      return new SalePayment(id, value, type, description, additionalInfo);
    }
  }
}
