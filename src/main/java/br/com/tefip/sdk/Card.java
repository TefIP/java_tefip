package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

/** A card of the terminal's queue. */
public final class Card {

  private final String id;
  private final String referenceId;
  private final CardType type;
  private final CardStatus status;
  private final String description;
  private final BigDecimal amount;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final CardLastAttempt lastAttempt;
  private final CardResult result;

  private Card(JsonFields json) {
    id = json.text("id");
    referenceId = json.text("referenceId");
    type = json.choice("type", CardType::fromWire);
    status = json.choice("status", CardStatus::fromWire);
    description = json.optionalText("description");
    amount = json.optionalNumber("amount");
    createdAt = json.unixTime("createdAt");
    updatedAt = json.unixTime("updatedAt");
    JsonFields attempt = json.optionalObject("lastAttempt");
    JsonFields cardResult = json.optionalObject("result");
    lastAttempt = attempt == null ? null : CardLastAttempt.read(attempt);
    result = cardResult == null ? null : CardResult.read(cardResult);
  }

  static Card read(JsonFields json) {
    return new Card(json);
  }

  /**
   * The id the terminal gave the card.
   *
   * @return the card id
   */
  public String getId() {
    return id;
  }

  public String getReferenceId() {
    return referenceId;
  }

  public CardType getType() {
    return type;
  }

  public CardStatus getStatus() {
    return status;
  }

  public Optional<String> getDescription() {
    return Optional.ofNullable(description);
  }

  public Optional<BigDecimal> getAmount() {
    return Optional.ofNullable(amount);
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Optional<CardLastAttempt> getLastAttempt() {
    return Optional.ofNullable(lastAttempt);
  }

  public Optional<CardResult> getResult() {
    return Optional.ofNullable(result);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Card && Arrays.equals(values(), ((Card) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("Card")
        .add("id", id)
        .add("referenceId", referenceId)
        .add("type", type)
        .add("status", status)
        .add("description", description)
        .add("amount", amount)
        .add("createdAt", createdAt)
        .add("updatedAt", updatedAt)
        .add("lastAttempt", lastAttempt)
        .add("result", result)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      id, referenceId, type, status, description, amount, createdAt, updatedAt, lastAttempt, result
    };
  }
}
