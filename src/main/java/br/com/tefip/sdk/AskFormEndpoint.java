package br.com.tefip.sdk;

import java.time.Duration;
import java.util.List;

/**
 * Asks the operator several questions on one screen: {@code POST /ask/form}. The call waits for a
 * person, so the client timeout does not apply.
 */
public final class AskFormEndpoint {

  private final Requester requester;

  AskFormEndpoint(Requester requester) {
    this.requester = requester;
  }

  public List<Answer> post(AskFormRequest form) {
    return post(form, null);
  }

  /**
   * Shows the form and waits for the answers.
   *
   * @param form the questions
   * @param timeout the time limit; without limit when {@code null}
   * @return one answer per question
   */
  public List<Answer> post(AskFormRequest form, Duration timeout) {
    AskFormRequest checked = Check.required(form, "form");
    Call call =
        Call.of("POST", "/ask/form")
            .withJson(JsonWriter.objectBytes(checked::write))
            .withKind(Call.Kind.WAITS_FOR_PERSON);
    return requester.parsed(
        call, timeout, root -> JsonFields.listOf(root, Answer::read, "response"));
  }
}
