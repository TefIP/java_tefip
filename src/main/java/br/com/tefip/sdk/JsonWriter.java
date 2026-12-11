package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class JsonWriter {

  private static final String HEX = "0123456789abcdef";

  private final StringBuilder out = new StringBuilder();
  private final Deque<Boolean> firstInScope = new ArrayDeque<>();
  private boolean afterName;

  private JsonWriter() {}

  static byte[] objectBytes(Consumer<JsonWriter> writeProperties) {
    return objectText(writeProperties).getBytes(StandardCharsets.UTF_8);
  }

  static String objectText(Consumer<JsonWriter> writeProperties) {
    JsonWriter writer = new JsonWriter();
    writer.beginObject();
    writeProperties.accept(writer);
    writer.endObject();
    return writer.out.toString();
  }

  static byte[] valueBytes(Consumer<JsonWriter> writeValue) {
    JsonWriter writer = new JsonWriter();
    writeValue.accept(writer);
    return writer.out.toString().getBytes(StandardCharsets.UTF_8);
  }

  JsonWriter value(String text) {
    separate();
    quote(text);
    return this;
  }

  JsonWriter string(String name, String value) {
    return name(name).value(value);
  }

  JsonWriter optionalString(String name, String value) {
    return value == null ? this : string(name, value);
  }

  JsonWriter number(String name, BigDecimal value) {
    name(name).separate();
    out.append(value.toPlainString());
    return this;
  }

  JsonWriter optionalNumber(String name, BigDecimal value) {
    return value == null ? this : number(name, value);
  }

  JsonWriter integer(String name, long value) {
    name(name).separate();
    out.append(value);
    return this;
  }

  JsonWriter optionalInteger(String name, Integer value) {
    return value == null ? this : integer(name, value);
  }

  JsonWriter optionalLong(String name, Long value) {
    return value == null ? this : integer(name, value);
  }

  JsonWriter flag(String name, boolean value) {
    name(name).separate();
    out.append(value);
    return this;
  }

  JsonWriter optionalFlag(String name, Boolean value) {
    return value == null ? this : flag(name, value);
  }

  JsonWriter optionalTree(String name, Object tree) {
    if (tree == null) {
      return this;
    }
    name(name).tree(tree);
    return this;
  }

  JsonWriter object(String name, Consumer<JsonWriter> writeProperties) {
    name(name).beginObject();
    writeProperties.accept(this);
    return endObject();
  }

  JsonWriter object(Consumer<JsonWriter> writeProperties) {
    beginObject();
    writeProperties.accept(this);
    return endObject();
  }

  <T> JsonWriter array(String name, Iterable<T> items, BiConsumer<JsonWriter, T> writeItem) {
    return name(name).array(items, writeItem);
  }

  <T> JsonWriter array(Iterable<T> items, BiConsumer<JsonWriter, T> writeItem) {
    open('[');
    for (T item : items) {
      writeItem.accept(this, item);
    }
    return close(']');
  }

  private void tree(Object tree) {
    if (tree instanceof Map) {
      object(
          writer ->
              ((Map<?, ?>) tree).forEach((key, value) -> writer.name((String) key).tree(value)));
      return;
    }
    if (tree instanceof List) {
      array((List<?>) tree, JsonWriter::tree);
      return;
    }
    scalar(tree);
  }

  private void scalar(Object value) {
    if (value instanceof String) {
      value((String) value);
      return;
    }
    separate();
    out.append(
        value instanceof BigDecimal ? ((BigDecimal) value).toPlainString() : String.valueOf(value));
  }

  private JsonWriter name(String name) {
    separate();
    quote(name);
    out.append(':');
    afterName = true;
    return this;
  }

  private JsonWriter beginObject() {
    return open('{');
  }

  private JsonWriter endObject() {
    return close('}');
  }

  private JsonWriter open(char bracket) {
    separate();
    out.append(bracket);
    firstInScope.push(Boolean.TRUE);
    return this;
  }

  private JsonWriter close(char bracket) {
    firstInScope.pop();
    out.append(bracket);
    return this;
  }

  private void separate() {
    if (afterName) {
      afterName = false;
      return;
    }
    if (firstInScope.isEmpty()) {
      return;
    }
    if (!firstInScope.pop()) {
      out.append(',');
    }
    firstInScope.push(Boolean.FALSE);
  }

  private void quote(String text) {
    out.append('"');
    for (int index = 0; index < text.length(); index++) {
      escape(text.charAt(index));
    }
    out.append('"');
  }

  private void escape(char character) {
    switch (character) {
      case '"':
        out.append("\\\"");
        return;
      case '\\':
        out.append("\\\\");
        return;
      case '\n':
        out.append("\\n");
        return;
      case '\r':
        out.append("\\r");
        return;
      case '\t':
        out.append("\\t");
        return;
      default:
        appendPlainOrUnicode(character);
    }
  }

  private void appendPlainOrUnicode(char character) {
    if (character >= ' ') {
      out.append(character);
      return;
    }
    out.append("\\u00").append(HEX.charAt(character >> 4)).append(HEX.charAt(character & 0xF));
  }
}
