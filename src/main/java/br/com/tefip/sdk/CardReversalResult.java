package br.com.tefip.sdk;

import java.util.Arrays;

/** The reversal a reversal card ran. */
public final class CardReversalResult {

  private final String transactionReferenceId;
  private final boolean alreadyReversed;

  private CardReversalResult(JsonFields json) {
    transactionReferenceId = json.text("transactionReferenceId");
    alreadyReversed = json.flag("alreadyReversed");
  }

  static CardReversalResult read(JsonFields json) {
    return new CardReversalResult(json);
  }

  public String getTransactionReferenceId() {
    return transactionReferenceId;
  }

  /**
   * Whether the transaction had been reversed before this card ran.
   *
   * @return {@code true} when nothing was reversed now
   */
  public boolean isAlreadyReversed() {
    return alreadyReversed;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof CardReversalResult
        && Arrays.equals(values(), ((CardReversalResult) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("CardReversalResult")
        .add("transactionReferenceId", transactionReferenceId)
        .add("alreadyReversed", alreadyReversed)
        .toString();
  }

  private Object[] values() {
    return new Object[] {transactionReferenceId, alreadyReversed};
  }
}
