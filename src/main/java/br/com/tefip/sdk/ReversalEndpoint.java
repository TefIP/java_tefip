package br.com.tefip.sdk;

/** Reversals of stored charges: {@code POST /transaction/{referenceId}/reversal}. */
public final class ReversalEndpoint {

  private final Requester requester;

  ReversalEndpoint(Requester requester) {
    this.requester = requester;
  }

  public TransactionResponse post(String referenceId) {
    return post(referenceId, MoneyCallOptions.none());
  }

  /**
   * Reverses a charge once. The SDK never sends the reversal again. When the call fails with {@link
   * TefIPException#isOutcomeUnknown()} {@code true}, read the transaction back before trying again.
   *
   * @param referenceId the reference of the charge; it cannot hold spaces, accents, {@code /},
   *     {@code ?}, {@code #} or {@code %}
   * @param options the caller name and the time limit; the client timeout does not apply
   * @return the result the terminal confirmed
   */
  public TransactionResponse post(String referenceId, MoneyCallOptions options) {
    String path = "/transaction/" + PathSegment.plain(referenceId, "referenceId") + "/reversal";
    Check.required(options, "options");
    Call call = Call.of("POST", path).withKind(Call.Kind.MOVES_MONEY);
    return requester.json(
        options.applyTo(call), options.getTimeout().orElse(null), TransactionResponse::read);
  }
}
