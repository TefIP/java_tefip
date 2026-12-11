package br.com.tefip.sdk;

import java.util.Arrays;

/** One question for {@code POST /ask}. */
public final class AskRequest {

  private final AskQuestion question;
  private final AskParameters parameters;

  private AskRequest(AskQuestion question, AskParameters parameters) {
    this.question = question;
    this.parameters = parameters;
  }

  public static AskRequest of(AskQuestion question) {
    return of(question, AskParameters.defaults());
  }

  public static AskRequest of(AskQuestion question, AskParameters parameters) {
    return new AskRequest(
        Check.required(question, "question"), Check.required(parameters, "parameters"));
  }

  public AskQuestion getQuestion() {
    return question;
  }

  public AskParameters getParameters() {
    return parameters;
  }

  void write(JsonWriter json) {
    parameters.write(json);
    json.object("question", question::writeFieldsOf);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AskRequest && Arrays.equals(values(), ((AskRequest) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("AskRequest").add("question", question).toString();
  }

  private Object[] values() {
    return new Object[] {question, parameters};
  }
}
