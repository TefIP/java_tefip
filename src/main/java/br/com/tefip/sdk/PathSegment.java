package br.com.tefip.sdk;

import java.nio.charset.StandardCharsets;

final class PathSegment {

  private static final String PLAIN_SYMBOLS = "-._~!$&'()*+,;=:@";
  private static final String UNRESERVED_SYMBOLS = "-._~";
  private static final String HEX = "0123456789ABCDEF";

  private PathSegment() {}

  static String plain(String value, String field) {
    if (value == null || isDotSegment(value) || !hasOnly(value, PLAIN_SYMBOLS)) {
      throw new TefIPValidationException(
          field + " must be non-empty, not \".\" or \"..\", without spaces, accents, / ? # or %");
    }
    return value;
  }

  static String encoded(String value, String field) {
    if (value == null || isDotSegment(value)) {
      throw new TefIPValidationException(field + " must be non-empty and not \".\" or \"..\"");
    }
    return percentEncoded(value);
  }

  static String percentEncoded(String value) {
    StringBuilder encoded = new StringBuilder();
    for (byte octet : value.getBytes(StandardCharsets.UTF_8)) {
      appendOctet(encoded, octet);
    }
    return encoded.toString();
  }

  static String saleEntryId(String id) {
    plain(id, "id");
    if (id.equals("clear")) {
      throw new TefIPValidationException(
          "id must not be \"clear\", which names the route that clears the list");
    }
    return id;
  }

  private static void appendOctet(StringBuilder encoded, byte octet) {
    char character = (char) (octet & 0xFF);
    if (isAsciiLetterOrDigit(character) || UNRESERVED_SYMBOLS.indexOf(character) >= 0) {
      encoded.append(character);
      return;
    }
    encoded.append('%').append(HEX.charAt((octet >> 4) & 0xF)).append(HEX.charAt(octet & 0xF));
  }

  private static boolean isDotSegment(String value) {
    return value.isEmpty() || value.equals(".") || value.equals("..");
  }

  private static boolean hasOnly(String value, String symbols) {
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (!isAsciiLetterOrDigit(character) && symbols.indexOf(character) < 0) {
        return false;
      }
    }
    return true;
  }

  private static boolean isAsciiLetterOrDigit(char character) {
    return (character >= 'a' && character <= 'z')
        || (character >= 'A' && character <= 'Z')
        || (character >= '0' && character <= '9');
  }
}
