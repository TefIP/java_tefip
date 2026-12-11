package br.com.tefip.sdk;

import java.time.Duration;

/** The discounts ({@code /sale/discount}) or the additions ({@code /sale/addition}) of the sale. */
public final class SaleAdjustmentEndpoint {

  private final SaleEntries entries;

  SaleAdjustmentEndpoint(Requester requester, String path) {
    entries = new SaleEntries(requester, path);
  }

  public SaleAdjustment post(SaleAdjustment adjustment) {
    return post(adjustment, null);
  }

  public SaleAdjustment post(SaleAdjustment adjustment, Duration timeout) {
    SaleAdjustment checked = Check.required(adjustment, "adjustment");
    return entries.post(checked.getId(), checked::write, SaleAdjustment::read, timeout);
  }

  public SaleAdjustment patch(String id, SaleAdjustment adjustment) {
    return patch(id, adjustment, null);
  }

  public SaleAdjustment patch(String id, SaleAdjustment adjustment, Duration timeout) {
    SaleAdjustment checked = Check.required(adjustment, "adjustment");
    return entries.patch(id, checked::write, SaleAdjustment::read, timeout);
  }

  public SaleCoupon delete(String id) {
    return delete(id, null);
  }

  public SaleCoupon delete(String id, Duration timeout) {
    return entries.delete(id, timeout);
  }

  public SaleCoupon clear() {
    return clear(null);
  }

  public SaleCoupon clear(Duration timeout) {
    return entries.clear(timeout);
  }
}
