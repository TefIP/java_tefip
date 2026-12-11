package br.com.tefip.sdk;

import java.time.Duration;

/** Ends the sale: {@code POST /sale/finalize} or {@code POST /sale/cancel}. */
public final class SaleClosingEndpoint {

  private final Requester requester;
  private final String path;

  SaleClosingEndpoint(Requester requester, String path) {
    this.requester = requester;
    this.path = path;
  }

  public SuccessResponse post() {
    return post((Duration) null);
  }

  public SuccessResponse post(Duration timeout) {
    return requester.json(Call.of("POST", path), timeout, SuccessResponse::read);
  }

  public SuccessResponse post(SaleClosingOptions options) {
    return post(options, null);
  }

  public SuccessResponse post(SaleClosingOptions options, Duration timeout) {
    SaleClosingOptions checked = Check.required(options, "options");
    Call call = Call.of("POST", path).withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
