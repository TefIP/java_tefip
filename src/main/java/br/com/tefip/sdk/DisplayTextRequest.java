package br.com.tefip.sdk;

import java.util.List;

/** Text lines shown on the terminal screen. */
public final class DisplayTextRequest {

  private final List<TextLine> content;
  private final String backgroundColor;
  private final Boolean showCloseButton;

  private DisplayTextRequest(Builder builder) {
    content = builder.content;
    backgroundColor = builder.backgroundColor;
    showCloseButton = builder.showCloseButton;
  }

  public static Builder builder(List<TextLine> content) {
    return new Builder(content);
  }

  public List<TextLine> getContent() {
    return content;
  }

  void write(JsonWriter json) {
    TextLine.writeAll(json, "content", content);
    json.optionalString("backgroundColor", backgroundColor)
        .optionalFlag("showCloseButton", showCloseButton);
  }

  @Override
  public String toString() {
    return ModelText.of("DisplayTextRequest").add("lines", content.size()).toString();
  }

  /** Builds a {@link DisplayTextRequest}. */
  public static final class Builder {

    private final List<TextLine> content;
    private String backgroundColor;
    private Boolean showCloseButton;

    private Builder(List<TextLine> content) {
      this.content = Check.nonEmptyCopy(content, "content");
    }

    /**
     * The background of the screen.
     *
     * @param color a color the terminal knows, such as {@code #003366} or {@code white}
     * @return this builder
     */
    public Builder backgroundColor(String color) {
      backgroundColor = color;
      return this;
    }

    public Builder showCloseButton(boolean value) {
      showCloseButton = value;
      return this;
    }

    public DisplayTextRequest build() {
      return new DisplayTextRequest(this);
    }
  }
}
