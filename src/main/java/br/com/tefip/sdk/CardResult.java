package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** What a finished queue card produced; only the part of its type is present. */
public final class CardResult {

  private final CardChargeResult charge;
  private final CardReversalResult reversal;
  private final List<Answer> answers;
  private final Boolean resolvedExternally;

  private CardResult(JsonFields json) {
    JsonFields chargeJson = json.optionalObject("charge");
    JsonFields reversalJson = json.optionalObject("reversal");
    charge = chargeJson == null ? null : CardChargeResult.read(chargeJson);
    reversal = reversalJson == null ? null : CardReversalResult.read(reversalJson);
    answers = json.optionalAbsentList("answers", Answer::read);
    resolvedExternally = json.optionalFlag("resolvedExternally");
  }

  static CardResult read(JsonFields json) {
    return new CardResult(json);
  }

  public Optional<CardChargeResult> getCharge() {
    return Optional.ofNullable(charge);
  }

  public Optional<CardReversalResult> getReversal() {
    return Optional.ofNullable(reversal);
  }

  public Optional<List<Answer>> getAnswers() {
    return Optional.ofNullable(answers);
  }

  /**
   * Whether the POS marked the card as done through {@code POST /card/{referenceId}/complete}.
   *
   * @return the flag, empty when the terminal sent none
   */
  public Optional<Boolean> getResolvedExternally() {
    return Optional.ofNullable(resolvedExternally);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof CardResult && Arrays.equals(values(), ((CardResult) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("CardResult")
        .add("charge", charge)
        .add("reversal", reversal)
        .add("answers", answers)
        .add("resolvedExternally", resolvedExternally)
        .toString();
  }

  private Object[] values() {
    return new Object[] {charge, reversal, answers, resolvedExternally};
  }
}
