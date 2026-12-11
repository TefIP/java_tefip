package br.com.tefip.sdk;

import java.time.Duration;
import java.util.List;

/** Charges and stored transactions: {@code /transaction}. */
public final class TransactionEndpoint {

  private final Requester requester;

  TransactionEndpoint(Requester requester) {
    this.requester = requester;
  }

  /**
   * Charges once, with no caller name and no time limit.
   *
   * @param request the charge
   * @return the result the terminal confirmed
   * @see #post(TransactionRequest, MoneyCallOptions)
   */
  public TransactionResponse post(TransactionRequest request) {
    return post(request, MoneyCallOptions.none());
  }

  /**
   * Charges once. The SDK never sends the charge again. When the call fails with {@link
   * TefIPException#isOutcomeUnknown()} {@code true}, the customer may have paid: read the
   * transaction back with {@link #get(String)} before charging again.
   *
   * @param request the charge
   * @param options the caller name and the time limit; the client timeout does not apply
   * @return the result the terminal confirmed
   */
  public TransactionResponse post(TransactionRequest request, MoneyCallOptions options) {
    Check.required(request, "request");
    Check.required(options, "options");
    Call call =
        Call.of("POST", "/transaction")
            .withJson(JsonWriter.objectBytes(request::write))
            .withKind(Call.Kind.MOVES_MONEY);
    return requester.json(
        options.applyTo(call), options.getTimeout().orElse(null), TransactionResponse::read);
  }

  public TransactionRecord get(String referenceId) {
    return get(referenceId, null);
  }

  public TransactionRecord get(String referenceId, Duration timeout) {
    Call call = Call.of("GET", "/transaction/" + PathSegment.plain(referenceId, "referenceId"));
    return requester.json(call, timeout, TransactionRecord::read);
  }

  public List<TransactionRecord> getAll() {
    return getAll(null);
  }

  public List<TransactionRecord> getAll(Duration timeout) {
    return requester.parsed(
        Call.of("GET", "/transaction"),
        timeout,
        root -> JsonFields.listOf(root, TransactionRecord::read, "response"));
  }
}
