package br.com.tefip.sdk;

import java.time.Duration;

/** The payments shown on the sale: {@code /sale/payment}. They record payments; none charges. */
public final class SalePaymentEndpoint {

  private final SaleEntries entries;

  SalePaymentEndpoint(Requester requester) {
    entries = new SaleEntries(requester, "/sale/payment");
  }

  public SalePayment post(SalePayment payment) {
    return post(payment, null);
  }

  public SalePayment post(SalePayment payment, Duration timeout) {
    SalePayment checked = Check.required(payment, "payment");
    return entries.post(checked.getId(), checked::write, SalePayment::read, timeout);
  }

  public SalePayment patch(String id, SalePayment payment) {
    return patch(id, payment, null);
  }

  public SalePayment patch(String id, SalePayment payment, Duration timeout) {
    SalePayment checked = Check.required(payment, "payment");
    return entries.patch(id, checked::write, SalePayment::read, timeout);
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
