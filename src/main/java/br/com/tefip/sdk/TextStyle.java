package br.com.tefip.sdk;

import java.util.Arrays;

/** How a printed or displayed text looks. Options left out keep the terminal's default. */
public final class TextStyle {

  private final Boolean bold;
  private final Boolean italic;
  private final Integer fontSize;
  private final String fontName;
  private final TextAlignment alignment;
  private final Boolean reverse;

  private TextStyle(Builder builder) {
    bold = builder.bold;
    italic = builder.italic;
    fontSize = builder.fontSize;
    fontName = builder.fontName;
    alignment = builder.alignment;
    reverse = builder.reverse;
  }

  public static Builder builder() {
    return new Builder();
  }

  static void writeOptional(JsonWriter json, TextStyle style) {
    if (style != null) {
      json.object("customization", style::write);
    }
  }

  private void write(JsonWriter json) {
    if (bold != null || italic != null) {
      json.object(
          "font_style",
          fontStyle -> fontStyle.optionalFlag("bold", bold).optionalFlag("italic", italic));
    }
    json.optionalString("font_name", fontName)
        .optionalInteger("font_size", fontSize)
        .optionalInteger("alignment", alignment == null ? null : Integer.valueOf(alignment.wire()))
        .optionalFlag("reverse", reverse);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TextStyle && Arrays.equals(values(), ((TextStyle) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TextStyle")
        .add("bold", bold)
        .add("italic", italic)
        .add("fontSize", fontSize)
        .add("fontName", fontName)
        .add("alignment", alignment)
        .add("reverse", reverse)
        .toString();
  }

  private Object[] values() {
    return new Object[] {bold, italic, fontSize, fontName, alignment, reverse};
  }

  /** Builds a {@link TextStyle}. */
  public static final class Builder {

    private Boolean bold;
    private Boolean italic;
    private Integer fontSize;
    private String fontName;
    private TextAlignment alignment;
    private Boolean reverse;

    private Builder() {}

    public Builder bold(boolean value) {
      bold = value;
      return this;
    }

    public Builder italic(boolean value) {
      italic = value;
      return this;
    }

    public Builder fontSize(int value) {
      fontSize = value;
      return this;
    }

    public Builder fontName(String value) {
      fontName = value;
      return this;
    }

    public Builder alignment(TextAlignment value) {
      alignment = value;
      return this;
    }

    /**
     * Prints light text on a dark background.
     *
     * @param value {@code true} for reverse video
     * @return this builder
     */
    public Builder reverse(boolean value) {
      reverse = value;
      return this;
    }

    public TextStyle build() {
      return new TextStyle(this);
    }
  }
}
