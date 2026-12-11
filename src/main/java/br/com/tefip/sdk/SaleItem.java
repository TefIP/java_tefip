package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/** An item of the sale on screen. The amounts are shown as given; the terminal charges none. */
public final class SaleItem {

  private final String id;
  private final String code;
  private final String description;
  private final BigDecimal quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal total;
  private final boolean canceled;
  private final BigDecimal discount;
  private final BigDecimal addition;
  private final String additionalInfo;

  private SaleItem(Builder builder) {
    id = builder.id;
    code = builder.code;
    description = builder.description;
    quantity = builder.quantity;
    unitPrice = builder.unitPrice;
    total = builder.total;
    canceled = builder.canceled;
    discount = builder.discount;
    addition = builder.addition;
    additionalInfo = builder.additionalInfo;
  }

  /**
   * Starts an item.
   *
   * @param id the item id; it names the item in the path, so it cannot be {@code clear} nor hold
   *     spaces, accents, {@code /}, {@code ?}, {@code #} or {@code %}
   * @param code the product code
   * @param description the product description
   * @param quantity the quantity
   * @param unitPrice the price of one unit
   * @param total the item total
   * @return the builder
   */
  public static Builder builder(
      String id,
      String code,
      String description,
      BigDecimal quantity,
      BigDecimal unitPrice,
      BigDecimal total) {
    return new Builder(id, code, description, quantity, unitPrice, total);
  }

  static SaleItem read(JsonFields json) {
    Builder builder =
        new Builder(
            json.text("id"),
            json.text("code"),
            json.text("description"),
            json.number("quantity"),
            json.number("unitPrice"),
            json.number("total"));
    Boolean canceled = json.optionalFlag("canceled");
    builder.canceled = canceled != null && canceled;
    builder.discount = json.optionalNumber("discount");
    builder.addition = json.optionalNumber("addition");
    builder.additionalInfo = json.optionalText("additionalInfo");
    return new SaleItem(builder);
  }

  public String getId() {
    return id;
  }

  public String getCode() {
    return code;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getQuantity() {
    return quantity;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public boolean isCanceled() {
    return canceled;
  }

  public Optional<BigDecimal> getDiscount() {
    return Optional.ofNullable(discount);
  }

  public Optional<BigDecimal> getAddition() {
    return Optional.ofNullable(addition);
  }

  public Optional<String> getAdditionalInfo() {
    return Optional.ofNullable(additionalInfo);
  }

  void write(JsonWriter json) {
    json.string("id", id)
        .string("code", code)
        .string("description", description)
        .number("quantity", quantity)
        .number("unitPrice", unitPrice)
        .number("total", total)
        .optionalFlag("canceled", canceled ? Boolean.TRUE : null)
        .optionalNumber("discount", discount)
        .optionalNumber("addition", addition)
        .optionalString("additionalInfo", additionalInfo);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SaleItem && Arrays.equals(values(), ((SaleItem) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SaleItem")
        .add("id", id)
        .add("code", code)
        .add("description", description)
        .add("quantity", quantity)
        .add("unitPrice", unitPrice)
        .add("total", total)
        .add("canceled", canceled)
        .add("discount", discount)
        .add("addition", addition)
        .add("additionalInfo", additionalInfo)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      id,
      code,
      description,
      quantity,
      unitPrice,
      total,
      canceled,
      discount,
      addition,
      additionalInfo
    };
  }

  /** Builds a {@link SaleItem}. */
  public static final class Builder {

    private final String id;
    private final String code;
    private final String description;
    private final BigDecimal quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal total;
    private boolean canceled;
    private BigDecimal discount;
    private BigDecimal addition;
    private String additionalInfo;

    private Builder(
        String id,
        String code,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal total) {
      this.id = Check.text(id, "id");
      this.code = Check.text(code, "code");
      this.description = Check.text(description, "description");
      this.quantity = Check.required(quantity, "quantity");
      this.unitPrice = Check.required(unitPrice, "unitPrice");
      this.total = Check.required(total, "total");
    }

    public Builder canceled(boolean value) {
      canceled = value;
      return this;
    }

    public Builder discount(BigDecimal value) {
      discount = value;
      return this;
    }

    public Builder addition(BigDecimal value) {
      addition = value;
      return this;
    }

    public Builder additionalInfo(String value) {
      additionalInfo = value;
      return this;
    }

    public SaleItem build() {
      return new SaleItem(this);
    }
  }
}
