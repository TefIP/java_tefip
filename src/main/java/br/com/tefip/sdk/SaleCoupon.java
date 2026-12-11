package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.List;

/** The whole sale on screen: its data, items, payments, adjustments and totals. */
public final class SaleCoupon {

  private final SaleData sale;
  private final List<SaleItem> items;
  private final List<SalePayment> payments;
  private final List<SaleAdjustment> discounts;
  private final List<SaleAdjustment> additions;
  private final SaleSummary summary;

  private SaleCoupon(JsonFields json) {
    sale = SaleData.read(json.object("sale"));
    items = json.list("items", SaleItem::read);
    payments = json.list("payments", SalePayment::read);
    discounts = json.list("discounts", SaleAdjustment::read);
    additions = json.list("additions", SaleAdjustment::read);
    summary = SaleSummary.read(json.object("summary"));
  }

  static SaleCoupon read(JsonFields json) {
    return new SaleCoupon(json);
  }

  public SaleData getSale() {
    return sale;
  }

  public List<SaleItem> getItems() {
    return items;
  }

  public List<SalePayment> getPayments() {
    return payments;
  }

  public List<SaleAdjustment> getDiscounts() {
    return discounts;
  }

  public List<SaleAdjustment> getAdditions() {
    return additions;
  }

  public SaleSummary getSummary() {
    return summary;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SaleCoupon && Arrays.equals(values(), ((SaleCoupon) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SaleCoupon")
        .add("sale", sale)
        .add("items", items)
        .add("payments", payments)
        .add("discounts", discounts)
        .add("additions", additions)
        .add("summary", summary)
        .toString();
  }

  private Object[] values() {
    return new Object[] {sale, items, payments, discounts, additions, summary};
  }
}
