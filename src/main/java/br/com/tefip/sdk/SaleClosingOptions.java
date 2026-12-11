package br.com.tefip.sdk;

import java.util.Arrays;

/** How the terminal ends the sale screen when the sale is finalized or cancelled. */
public final class SaleClosingOptions {

  private final String message;
  private final Boolean showMessage;
  private final Boolean showCloseButton;
  private final Boolean showResultScreen;
  private final String buttonCloseText;
  private final Integer messageInterval;

  private SaleClosingOptions(Builder builder) {
    message = builder.message;
    showMessage = builder.showMessage;
    showCloseButton = builder.showCloseButton;
    showResultScreen = builder.showResultScreen;
    buttonCloseText = builder.buttonCloseText;
    messageInterval = builder.messageInterval;
  }

  public static Builder builder() {
    return new Builder();
  }

  void write(JsonWriter json) {
    json.optionalString("message", message)
        .optionalFlag("showMessage", showMessage)
        .optionalFlag("showCloseButton", showCloseButton)
        .optionalFlag("showResultScreen", showResultScreen)
        .optionalString("buttonCloseText", buttonCloseText)
        .optionalInteger("messageInterval", messageInterval);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof SaleClosingOptions
        && Arrays.equals(values(), ((SaleClosingOptions) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("SaleClosingOptions")
        .add("message", message)
        .add("showMessage", showMessage)
        .add("showCloseButton", showCloseButton)
        .add("showResultScreen", showResultScreen)
        .add("buttonCloseText", buttonCloseText)
        .add("messageInterval", messageInterval)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      message, showMessage, showCloseButton, showResultScreen, buttonCloseText, messageInterval
    };
  }

  /** Builds a {@link SaleClosingOptions}. Options left out keep the terminal's default. */
  public static final class Builder {

    private String message;
    private Boolean showMessage;
    private Boolean showCloseButton;
    private Boolean showResultScreen;
    private String buttonCloseText;
    private Integer messageInterval;

    private Builder() {}

    public Builder message(String text) {
      message = text;
      return this;
    }

    public Builder showMessage(boolean value) {
      showMessage = value;
      return this;
    }

    public Builder showCloseButton(boolean value) {
      showCloseButton = value;
      return this;
    }

    public Builder showResultScreen(boolean value) {
      showResultScreen = value;
      return this;
    }

    public Builder buttonCloseText(String text) {
      buttonCloseText = text;
      return this;
    }

    /**
     * How long the message stays on screen.
     *
     * @param milliseconds the time in milliseconds
     * @return this builder
     */
    public Builder messageInterval(int milliseconds) {
      messageInterval = milliseconds;
      return this;
    }

    public SaleClosingOptions build() {
      return new SaleClosingOptions(this);
    }
  }
}
