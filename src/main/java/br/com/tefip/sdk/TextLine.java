package br.com.tefip.sdk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** One line of a printed receipt or of a text screen. */
public final class TextLine {

  private final String kind;
  private final Consumer<JsonWriter> writeLine;

  private TextLine(String kind, Consumer<JsonWriter> writeLine) {
    this.kind = kind;
    this.writeLine = writeLine;
  }

  public static TextLine text(String content) {
    return text(content, null, null);
  }

  public static TextLine text(String content, TextStyle style) {
    return text(content, style, null);
  }

  /**
   * A line of text.
   *
   * @param content the text
   * @param style how it looks; the terminal's default when {@code null}
   * @param sensitiveContent text the terminal treats as sensitive, sent as {@code sensive_content};
   *     none when {@code null}
   * @return the line
   */
  public static TextLine text(String content, TextStyle style, String sensitiveContent) {
    Check.text(content, "content");
    return new TextLine(
        "text",
        json -> {
          TextStyle.writeOptional(json, style);
          json.string("content", content).optionalString("sensive_content", sensitiveContent);
        });
  }

  public static TextLine divider() {
    return new TextLine("divider", json -> json.flag("divider", true));
  }

  public static TextLine jump() {
    return jump(1);
  }

  /**
   * Blank lines.
   *
   * @param lines how many, 1 or more
   * @return the line
   */
  public static TextLine jump(int lines) {
    Check.atLeastOne(lines, "lines");
    return new TextLine("jump", json -> json.integer("jump", lines));
  }

  public static TextLine columns(TextCell... cells) {
    return columns(cells == null ? null : Arrays.asList(cells));
  }

  public static TextLine columns(List<TextCell> cells) {
    List<TextCell> copy = Check.nonEmptyCopy(cells, "cells");
    return new TextLine(
        "columns", json -> json.array("column", copy, (item, cell) -> cell.write(item)));
  }

  /**
   * A table with a header and rows of cells.
   *
   * @param header the header cells, at least one
   * @param rows the rows, each with at least one cell
   * @return the line
   */
  public static TextLine table(List<TextCell> header, List<List<TextCell>> rows) {
    List<TextCell> headerCopy = Check.nonEmptyCopy(header, "header");
    List<List<TextCell>> rowsCopy = new ArrayList<>();
    for (List<TextCell> row : Check.required(rows, "rows")) {
      rowsCopy.add(Check.nonEmptyCopy(row, "rows[]"));
    }
    List<List<TextCell>> rowsView = Collections.unmodifiableList(rowsCopy);
    return new TextLine(
        "table",
        json ->
            json.array(
                "column",
                Collections.singletonList(headerCopy),
                (item, ignored) -> item.object(table -> writeTable(table, headerCopy, rowsView))));
  }

  public static TextLine qrCode(String content) {
    return qrCode(content, null, null);
  }

  /**
   * A QR code.
   *
   * @param content the encoded text
   * @param size the size; the terminal's default when {@code null}
   * @param level the error correction level; the terminal's default when {@code null}
   * @return the line
   */
  public static TextLine qrCode(String content, Integer size, QrCodeLevel level) {
    Check.text(content, "content");
    return new TextLine(
        "qrcode",
        json ->
            json.object(
                "qrcode",
                qrCode ->
                    qrCode
                        .optionalInteger("size", size)
                        .string("content", content)
                        .optionalString("level", level == null ? null : level.wire())));
  }

  static void writeAll(JsonWriter json, List<TextLine> lines) {
    json.array(Check.nonEmptyCopy(lines, "content"), (item, line) -> line.write(item));
  }

  static void writeAll(JsonWriter json, String name, List<TextLine> lines) {
    json.array(name, Check.nonEmptyCopy(lines, name), (item, line) -> line.write(item));
  }

  private void write(JsonWriter json) {
    json.object(line -> line.object("line", writeLine));
  }

  private static void writeTable(
      JsonWriter table, List<TextCell> header, List<List<TextCell>> rows) {
    table
        .array("header", header, (item, cell) -> cell.write(item))
        .array(
            "items",
            rows,
            (item, row) -> item.array(row, (cellItem, cell) -> cell.write(cellItem)));
  }

  @Override
  public String toString() {
    return "TextLine{kind=" + kind + "}";
  }
}
