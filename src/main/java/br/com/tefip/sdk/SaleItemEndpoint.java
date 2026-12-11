package br.com.tefip.sdk;

import java.time.Duration;

/** The items of the sale: {@code /sale/item}. */
public final class SaleItemEndpoint {

  private final SaleEntries entries;

  SaleItemEndpoint(Requester requester) {
    entries = new SaleEntries(requester, "/sale/item");
  }

  public SaleItem post(SaleItem item) {
    return post(item, null);
  }

  public SaleItem post(SaleItem item, Duration timeout) {
    SaleItem checked = Check.required(item, "item");
    return entries.post(checked.getId(), checked::write, SaleItem::read, timeout);
  }

  public SaleItem patch(String id, SaleItem item) {
    return patch(id, item, null);
  }

  public SaleItem patch(String id, SaleItem item, Duration timeout) {
    SaleItem checked = Check.required(item, "item");
    return entries.patch(id, checked::write, SaleItem::read, timeout);
  }

  public SaleCoupon delete(String id) {
    return delete(id, null);
  }

  public SaleCoupon delete(String id, Duration timeout) {
    return entries.delete(id, timeout);
  }

  /**
   * Marks the item as canceled; it stays on the coupon.
   *
   * @param id the item id
   * @return the sale
   */
  public SaleCoupon cancel(String id) {
    return cancel(id, null);
  }

  public SaleCoupon cancel(String id, Duration timeout) {
    return entries.cancel(id, timeout);
  }

  public SaleCoupon clear() {
    return clear(null);
  }

  public SaleCoupon clear(Duration timeout) {
    return entries.clear(timeout);
  }
}
