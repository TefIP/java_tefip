package br.com.tefip.sdk;

import java.time.Duration;

/**
 * The terminal's order queue: {@code /card}. Queuing charges nothing: the operator runs the cards
 * later. The path carries the POS reference id, percent-encoded.
 */
public final class CardEndpoint {

  private final Requester requester;

  CardEndpoint(Requester requester) {
    this.requester = requester;
  }

  public Card post(CardRequest request) {
    return post(request, null);
  }

  /**
   * Queues an order. Posting the same reference id again returns the card already queued.
   *
   * @param request the order
   * @param timeout the time limit; the client timeout when {@code null}
   * @return the card
   */
  public Card post(CardRequest request, Duration timeout) {
    CardRequest checked = Check.required(request, "request");
    Call call = Call.of("POST", "/card").withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, Card::read);
  }

  public Card get(String referenceId) {
    return get(referenceId, null);
  }

  public Card get(String referenceId, Duration timeout) {
    return requester.json(Call.of("GET", pathOf(referenceId)), timeout, Card::read);
  }

  /**
   * Cancels a card that has not run.
   *
   * @param referenceId the reference id of the card
   * @return the card
   */
  public Card delete(String referenceId) {
    return delete(referenceId, null);
  }

  public Card delete(String referenceId, Duration timeout) {
    return requester.json(Call.of("DELETE", pathOf(referenceId)), timeout, Card::read);
  }

  /**
   * Marks a card as done outside the terminal.
   *
   * @param referenceId the reference id of the card
   * @return the card
   */
  public Card complete(String referenceId) {
    return complete(referenceId, null);
  }

  public Card complete(String referenceId, Duration timeout) {
    Call call = Call.of("POST", pathOf(referenceId) + "/complete");
    return requester.json(call, timeout, Card::read);
  }

  private static String pathOf(String referenceId) {
    return "/card/" + PathSegment.encoded(referenceId, "referenceId");
  }
}
