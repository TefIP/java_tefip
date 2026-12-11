package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/** The customer and seller data of the sale on screen. Every field is optional. */
public final class SaleData {

  private final String customerDocument;
  private final String customerName;
  private final String sellerName;
  private final String additionalInfo;
  private final BigDecimal total;

  private SaleData(
      String customerDocument,
      String customerName,
      String sellerName,
      String additionalInfo,
      BigDecimal total) {
    this.customerDocument = customerDocument;
    this.customerName = customerName;
    this.sellerName = sellerName;
    this.additionalInfo = additionalInfo;
    this.total = total;
  }

  public static Builder builder() {
    return new Builder();
  }

  static SaleData read(JsonFields json) {
    return new SaleData(
        json.optionalText("customerDocument"),
        json.optionalText("customerName"),
        json.optionalText("sellerName"),
        json.optionalText("additionalInfo"),
        json.optionalNumber("total"));
  }

  public Optional<String> getCustomerDocument() {
    return Optional.ofNullable(customerDocument);
  }

  public Optional<String> getCustomerName() {
    return Optional.ofNullable(customerName);
  }

  public Optional<String> getSellerName() {
    return Optional.ofNullable(sellerName);
  }

  public Optional<String> getAdditionalInfo() {
    return Optional.ofNullable(additionalInfo);
  }

  public Optional<BigDecimal> getTotal() {
    return Optional.ofNullable(total);
  }

  void write(JsonWriter json) {
    json.optionalString("customerDocument", customerDocument)
        .optionalString("customerName", customerName)
        .optionalString("sellerName", sellerName)
        .optionalString("additionalInfo", additionalInfo)
        .optionalNumber("total", total);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SaleData && Arrays.equals(values(), ((SaleData) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SaleData")
        .add("customerDocument", customerDocument)
        .add("customerName", customerName)
        .add("sellerName", sellerName)
        .add("additionalInfo", additionalInfo)
        .add("total", total)
        .toString();
  }

  private Object[] values() {
    return new Object[] {customerDocument, customerName, sellerName, additionalInfo, total};
  }

  /** Builds a {@link SaleData}. */
  public static final class Builder {

    private String customerDocument;
    private String customerName;
    private String sellerName;
    private String additionalInfo;
    private BigDecimal total;

    private Builder() {}

    public Builder customerDocument(String value) {
      customerDocument = value;
      return this;
    }

    public Builder customerName(String value) {
      customerName = value;
      return this;
    }

    public Builder sellerName(String value) {
      sellerName = value;
      return this;
    }

    public Builder additionalInfo(String value) {
      additionalInfo = value;
      return this;
    }

    public Builder total(BigDecimal value) {
      total = value;
      return this;
    }

    public SaleData build() {
      return new SaleData(customerDocument, customerName, sellerName, additionalInfo, total);
    }
  }
}
