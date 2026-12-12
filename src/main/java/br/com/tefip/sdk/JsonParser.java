package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class JsonParser {

  private static final int MAX_DEPTH = 512;
  private static final int LARGEST_SCALE = 9999;

  private final String text;
  private int position;
  private int depth;

  private JsonParser(String text) {
    this.text = text;
  }

  static Object parse(byte[] utf8) {
    return parse(decode(utf8));
  }

  static Object parse(String text) {
    JsonParser parser = new JsonParser(text);
    Object value = parser.readValue();
    parser.skipWhitespace();
    if (parser.position != text.length()) {
      throw parser.error("text after the JSON value");
    }
    return value;
  }

  private static String decode(byte[] utf8) {
    try {
      return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(utf8)).toString();
    } catch (CharacterCodingException exception) {
      throw new JsonSyntaxException("The body is not valid UTF-8");
    }
  }

  private Object readValue() {
    skipWhitespace();
    char next = peek();
    if (next == '{') {
      return readNested(true);
    }
    if (next == '[') {
      return readNested(false);
    }
    if (next == '"') {
      return readString();
    }
    if (next == '-' || isDigit(next)) {
      return readNumber();
    }
    return readLiteral();
  }

  private Object readNested(boolean isObject) {
    if (++depth > MAX_DEPTH) {
      throw error("nesting deeper than " + MAX_DEPTH);
    }
    Object value = isObject ? readObject() : readArray();
    depth--;
    return value;
  }

  private Map<String, Object> readObject() {
    expect('{');
    Map<String, Object> members = new LinkedHashMap<>();
    skipWhitespace();
    if (take('}')) {
      return Collections.unmodifiableMap(members);
    }
    do {
      readMember(members);
      skipWhitespace();
    } while (take(','));
    expect('}');
    return Collections.unmodifiableMap(members);
  }

  private void readMember(Map<String, Object> members) {
    skipWhitespace();
    if (peek() != '"') {
      throw error("a member name");
    }
    String name = readString();
    skipWhitespace();
    expect(':');
    members.put(name, readValue());
  }

  private List<Object> readArray() {
    expect('[');
    List<Object> items = new ArrayList<>();
    skipWhitespace();
    if (take(']')) {
      return Collections.unmodifiableList(items);
    }
    do {
      items.add(readValue());
      skipWhitespace();
    } while (take(','));
    expect(']');
    return Collections.unmodifiableList(items);
  }

  private String readString() {
    expect('"');
    StringBuilder value = new StringBuilder();
    while (true) {
      char next = next();
      if (next == '"') {
        return value.toString();
      }
      if (next < ' ') {
        throw error("an escaped control character");
      }
      value.append(next == '\\' ? readEscape() : next);
    }
  }

  private char readEscape() {
    char escape = next();
    switch (escape) {
      case '"':
      case '\\':
      case '/':
        return escape;
      case 'b':
        return '\b';
      case 'f':
        return '\f';
      case 'n':
        return '\n';
      case 'r':
        return '\r';
      case 't':
        return '\t';
      case 'u':
        return readUnicodeEscape();
      default:
        throw error("a valid escape");
    }
  }

  private char readUnicodeEscape() {
    if (position + 4 > text.length()) {
      throw error("four hex digits");
    }
    int code = 0;
    for (int index = 0; index < 4; index++) {
      int digit = Character.digit(text.charAt(position++), 16);
      if (digit < 0) {
        throw error("four hex digits");
      }
      code = code * 16 + digit;
    }
    return (char) code;
  }

  private BigDecimal readNumber() {
    int start = position;
    take('-');
    readIntegerPart();
    if (take('.')) {
      readDigits();
    }
    if (take('e') || take('E')) {
      if (!take('+')) {
        take('-');
      }
      readDigits();
    }
    BigDecimal number;
    try {
      number = new BigDecimal(text.substring(start, position));
    } catch (NumberFormatException exception) {
      position = start;
      throw error("a number that fits");
    }
    if (Math.abs((long) number.scale()) > LARGEST_SCALE) {
      position = start;
      throw error("a number that fits");
    }
    return number;
  }

  private void readIntegerPart() {
    if (take('0')) {
      return;
    }
    readDigits();
  }

  private void readDigits() {
    int start = position;
    while (position < text.length() && isDigit(text.charAt(position))) {
      position++;
    }
    if (position == start) {
      throw error("a digit");
    }
  }

  private Object readLiteral() {
    if (text.startsWith("true", position)) {
      position += 4;
      return Boolean.TRUE;
    }
    if (text.startsWith("false", position)) {
      position += 5;
      return Boolean.FALSE;
    }
    if (text.startsWith("null", position)) {
      position += 4;
      return null;
    }
    throw error("a JSON value");
  }

  private void skipWhitespace() {
    while (position < text.length() && isWhitespace(text.charAt(position))) {
      position++;
    }
  }

  private static boolean isWhitespace(char character) {
    return character == ' ' || character == '\t' || character == '\n' || character == '\r';
  }

  private static boolean isDigit(char character) {
    return character >= '0' && character <= '9';
  }

  private char peek() {
    if (position >= text.length()) {
      throw error("more JSON");
    }
    return text.charAt(position);
  }

  private char next() {
    char next = peek();
    position++;
    return next;
  }

  private boolean take(char expected) {
    if (position < text.length() && text.charAt(position) == expected) {
      position++;
      return true;
    }
    return false;
  }

  private void expect(char expected) {
    if (!take(expected)) {
      throw error("'" + expected + "'");
    }
  }

  private JsonSyntaxException error(String expected) {
    return new JsonSyntaxException("Invalid JSON at offset " + position + ": expected " + expected);
  }
}
