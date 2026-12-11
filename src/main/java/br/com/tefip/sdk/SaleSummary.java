package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;

/** The totals of the sale, as the terminal computed them. */
public final class SaleSummary {

  private final BigDecimal subtotal;
  private final BigDecimal discount;
  private final BigDecimal itemDiscount;
  private final BigDecimal itemAddition;
  private final BigDecimal surcharge;
  private final BigDecimal total;

  private SaleSummary(JsonFields json) {
    subtotal = json.number("subtotal");
    discount = json.number("discount");
    itemDiscount = json.number("itemDiscount");
    itemAddition = json.number("itemAddition");
    surcharge = json.number("surcharge");
    total = json.number("total");
  }

  static SaleSummary read(JsonFields json) {
    return new SaleSummary(json);
  }

  public BigDecimal getSubtotal() {
    return subtotal;
  }

  public BigDecimal getDiscount() {
    return discount;
  }

  public BigDecimal getItemDiscount() {
    return itemDiscount;
  }

  public BigDecimal getItemAddition() {
    return itemAddition;
  }

  public BigDecimal getSurcharge() {
    return surcharge;
  }

  public BigDecimal getTotal() {
    return total;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SaleSummary && Arrays.equals(values(), ((SaleSummary) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SaleSummary")
        .add("subtotal", subtotal)
        .add("discount", discount)
        .add("itemDiscount", itemDiscount)
        .add("itemAddition", itemAddition)
        .add("surcharge", surcharge)
        .add("total", total)
        .toString();
  }

  private Object[] values() {
    return new Object[] {subtotal, discount, itemDiscount, itemAddition, surcharge, total};
  }
}
