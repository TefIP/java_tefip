package br.com.tefip.sdk;

import java.time.Duration;
import java.util.function.Consumer;
import java.util.function.Function;

final class SaleEntries {

  private final Requester requester;
  private final String path;

  SaleEntries(Requester requester, String path) {
    this.requester = requester;
    this.path = path;
  }

  <T> T post(
      String id, Consumer<JsonWriter> write, Function<JsonFields, T> read, Duration timeout) {
    PathSegment.saleEntryId(id);
    Call call = Call.of("POST", path).withJson(JsonWriter.objectBytes(write));
    return requester.json(call, timeout, read);
  }

  <T> T patch(
      String id, Consumer<JsonWriter> write, Function<JsonFields, T> read, Duration timeout) {
    Call call = Call.of("PATCH", pathOf(id)).withJson(JsonWriter.objectBytes(write));
    return requester.json(call, timeout, read);
  }

  SaleCoupon delete(String id, Duration timeout) {
    return requester.json(Call.of("DELETE", pathOf(id)), timeout, SaleCoupon::read);
  }

  SaleCoupon cancel(String id, Duration timeout) {
    return requester.json(Call.of("POST", pathOf(id) + "/cancel"), timeout, SaleCoupon::read);
  }

  SaleCoupon clear(Duration timeout) {
    return requester.json(Call.of("DELETE", path + "/clear"), timeout, SaleCoupon::read);
  }

  private String pathOf(String id) {
    return path + "/" + PathSegment.saleEntryId(id);
  }
}
