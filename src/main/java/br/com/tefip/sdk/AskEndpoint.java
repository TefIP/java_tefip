package br.com.tefip.sdk;

import java.time.Duration;

/**
 * Asks the operator one question: {@code POST /ask}. The call waits for a person, so the client
 * timeout does not apply. A cancelled question fails with HTTP 499.
 */
public final class AskEndpoint {

  private final Requester requester;

  AskEndpoint(Requester requester) {
    this.requester = requester;
  }

  public Answer post(AskRequest request) {
    return post(request, null);
  }

  /**
   * Asks the question and waits for the answer.
   *
   * @param request the question
   * @param timeout the time limit; without limit when {@code null}
   * @return the answer
   */
  public Answer post(AskRequest request, Duration timeout) {
    AskRequest checked = Check.required(request, "request");
    Call call =
        Call.of("POST", "/ask")
            .withJson(JsonWriter.objectBytes(checked::write))
            .withKind(Call.Kind.WAITS_FOR_PERSON);
    return requester.json(call, timeout, Answer::read);
  }
}
