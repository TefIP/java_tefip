package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.Optional;

/** One cell of a column line or of a table. */
public final class TextCell {

  private final String content;
  private final Integer size;
  private final TextStyle style;

  private TextCell(String content, Integer size, TextStyle style) {
    this.content = content;
    this.size = size;
    this.style = style;
  }

  public static TextCell of(String content) {
    return new TextCell(Check.text(content, "content"), null, null);
  }

  /**
   * Sets the width of the cell.
   *
   * @param percent the share of the line, in percent
   * @return a copy of this cell with the width
   */
  public TextCell withSize(int percent) {
    return new TextCell(content, percent, style);
  }

  public TextCell withStyle(TextStyle textStyle) {
    return new TextCell(content, size, Check.required(textStyle, "style"));
  }

  public String getContent() {
    return content;
  }

  public Optional<Integer> getSize() {
    return Optional.ofNullable(size);
  }

  public Optional<TextStyle> getStyle() {
    return Optional.ofNullable(style);
  }

  void write(JsonWriter json) {
    json.object(
        cell ->
            cell.object(
                "row",
                row -> {
                  TextStyle.writeOptional(row, style);
                  row.string("content", content).optionalInteger("size", size);
                }));
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TextCell && Arrays.equals(values(), ((TextCell) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TextCell")
        .add("content", content)
        .add("size", size)
        .add("style", style)
        .toString();
  }

  private Object[] values() {
    return new Object[] {content, size, style};
  }
}
