package br.com.tefip.sdk;

import java.util.Arrays;

/** How the question screen behaves. Options left out keep the terminal's default. */
public final class AskParameters {

  private static final AskParameters DEFAULTS = new Builder().build();

  private final String buttonText;
  private final Boolean showCancelButton;
  private final String buttonCancelText;
  private final Boolean showSuccessMessage;
  private final String successMessage;
  private final Integer successMessageInterval;
  private final Boolean confirmAnswer;

  private AskParameters(Builder builder) {
    buttonText = builder.buttonText;
    showCancelButton = builder.showCancelButton;
    buttonCancelText = builder.buttonCancelText;
    showSuccessMessage = builder.showSuccessMessage;
    successMessage = builder.successMessage;
    successMessageInterval = builder.successMessageInterval;
    confirmAnswer = builder.confirmAnswer;
  }

  public static Builder builder() {
    return new Builder();
  }

  static AskParameters defaults() {
    return DEFAULTS;
  }

  void write(JsonWriter json) {
    json.object(
        "parameters",
        parameters ->
            parameters
                .optionalString("buttonText", buttonText)
                .optionalFlag("showCancelButton", showCancelButton)
                .optionalString("buttonCancelText", buttonCancelText)
                .optionalFlag("showSuccessMessage", showSuccessMessage)
                .optionalString("successMessage", successMessage)
                .optionalInteger("successMessageInterval", successMessageInterval)
                .optionalFlag("confirmAnswer", confirmAnswer));
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof AskParameters
        && Arrays.equals(values(), ((AskParameters) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("AskParameters")
        .add("buttonText", buttonText)
        .add("showCancelButton", showCancelButton)
        .add("buttonCancelText", buttonCancelText)
        .add("showSuccessMessage", showSuccessMessage)
        .add("successMessage", successMessage)
        .add("successMessageInterval", successMessageInterval)
        .add("confirmAnswer", confirmAnswer)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      buttonText,
      showCancelButton,
      buttonCancelText,
      showSuccessMessage,
      successMessage,
      successMessageInterval,
      confirmAnswer
    };
  }

  /** Builds {@link AskParameters}. */
  public static final class Builder {

    private String buttonText;
    private Boolean showCancelButton;
    private String buttonCancelText;
    private Boolean showSuccessMessage;
    private String successMessage;
    private Integer successMessageInterval;
    private Boolean confirmAnswer;

    private Builder() {}

    public Builder buttonText(String text) {
      buttonText = text;
      return this;
    }

    public Builder showCancelButton(boolean value) {
      showCancelButton = value;
      return this;
    }

    public Builder buttonCancelText(String text) {
      buttonCancelText = text;
      return this;
    }

    public Builder showSuccessMessage(boolean value) {
      showSuccessMessage = value;
      return this;
    }

    public Builder successMessage(String text) {
      successMessage = text;
      return this;
    }

    /**
     * How long the success message stays on screen.
     *
     * @param milliseconds the time in milliseconds
     * @return this builder
     */
    public Builder successMessageInterval(int milliseconds) {
      successMessageInterval = milliseconds;
      return this;
    }

    public Builder confirmAnswer(boolean value) {
      confirmAnswer = value;
      return this;
    }

    public AskParameters build() {
      return new AskParameters(this);
    }
  }
}
