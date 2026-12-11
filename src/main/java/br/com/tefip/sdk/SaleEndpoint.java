package br.com.tefip.sdk;

import java.time.Duration;

/** The sale on screen: {@code /sale}. Only one sale is active at a time. */
public final class SaleEndpoint {

  private final Requester requester;

  SaleEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SaleCoupon get() {
    return get(null);
  }

  public SaleCoupon get(Duration timeout) {
    return requester.json(Call.of("GET", "/sale"), timeout, SaleCoupon::read);
  }

  public SaleCoupon post() {
    return post(SaleData.builder().build(), null);
  }

  public SaleCoupon post(SaleData sale) {
    return post(sale, null);
  }

  /**
   * Opens a sale. The terminal answers HTTP 409 while another sale is active.
   *
   * @param sale the customer and seller data
   * @param timeout the time limit; the client timeout when {@code null}
   * @return the new sale
   */
  public SaleCoupon post(SaleData sale, Duration timeout) {
    SaleData checked = Check.required(sale, "sale");
    Call call = Call.of("POST", "/sale").withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SaleCoupon::read);
  }

  public SaleCoupon patch(SaleData sale) {
    return patch(sale, null);
  }

  public SaleCoupon patch(SaleData sale, Duration timeout) {
    SaleData checked = Check.required(sale, "sale");
    Call call = Call.of("PATCH", "/sale").withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SaleCoupon::read);
  }

  public SaleCoupon clear() {
    return clear(null);
  }

  public SaleCoupon clear(Duration timeout) {
    return requester.json(Call.of("DELETE", "/sale/clear"), timeout, SaleCoupon::read);
  }
}
