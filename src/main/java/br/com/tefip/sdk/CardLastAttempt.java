package br.com.tefip.sdk;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

/** The last run of a queue card. */
public final class CardLastAttempt {

  private final String attemptId;
  private final CardAttemptOutcome outcome;
  private final String message;
  private final Instant finishedAt;

  private CardLastAttempt(JsonFields json) {
    attemptId = json.text("attemptId");
    outcome = json.choice("outcome", CardAttemptOutcome::fromWire);
    message = json.optionalText("message");
    finishedAt = json.optionalUnixTime("finishedAt");
  }

  static CardLastAttempt read(JsonFields json) {
    return new CardLastAttempt(json);
  }

  public String getAttemptId() {
    return attemptId;
  }

  public CardAttemptOutcome getOutcome() {
    return outcome;
  }

  public Optional<String> getMessage() {
    return Optional.ofNullable(message);
  }

  public Optional<Instant> getFinishedAt() {
    return Optional.ofNullable(finishedAt);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof CardLastAttempt
        && Arrays.equals(values(), ((CardLastAttempt) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("CardLastAttempt")
        .add("attemptId", attemptId)
        .add("outcome", outcome)
        .add("message", message)
        .add("finishedAt", finishedAt)
        .toString();
  }

  private Object[] values() {
    return new Object[] {attemptId, outcome, message, finishedAt};
  }
}
