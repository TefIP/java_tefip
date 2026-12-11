package br.com.tefip.sdk;

/** The terminal's confirmation of a command, with its message. */
public final class SuccessResponse {

  private final String message;

  private SuccessResponse(String message) {
    this.message = message;
  }

  static SuccessResponse read(JsonFields json) {
    return new SuccessResponse(json.text("message"));
  }

  public String getMessage() {
    return message;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SuccessResponse && message.equals(((SuccessResponse) other).message);
  }

  @Override
  public int hashCode() {
    return message.hashCode();
  }

  @Override
  public String toString() {
    return ModelText.of("SuccessResponse").add("message", message).toString();
  }
}
