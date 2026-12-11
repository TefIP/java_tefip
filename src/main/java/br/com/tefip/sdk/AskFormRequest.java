package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.List;

/** Several questions on one screen, for {@code POST /ask/form}. */
public final class AskFormRequest {

  private final List<AskQuestion> questions;
  private final AskParameters parameters;

  private AskFormRequest(List<AskQuestion> questions, AskParameters parameters) {
    this.questions = questions;
    this.parameters = parameters;
  }

  public static AskFormRequest of(List<AskQuestion> questions) {
    return of(questions, AskParameters.defaults());
  }

  public static AskFormRequest of(List<AskQuestion> questions, AskParameters parameters) {
    return new AskFormRequest(
        Check.nonEmptyCopy(questions, "questions"), Check.required(parameters, "parameters"));
  }

  public List<AskQuestion> getQuestions() {
    return questions;
  }

  public AskParameters getParameters() {
    return parameters;
  }

  void write(JsonWriter json) {
    parameters.write(json);
    json.array("questions", questions, (item, question) -> question.write(item));
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AskFormRequest
        && Arrays.equals(values(), ((AskFormRequest) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("AskFormRequest").add("questions", questions).toString();
  }

  private Object[] values() {
    return new Object[] {questions, parameters};
  }
}
