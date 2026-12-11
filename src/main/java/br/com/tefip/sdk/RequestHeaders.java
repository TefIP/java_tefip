package br.com.tefip.sdk;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class RequestHeaders {

  private static final String TOKEN_SYMBOLS = "!#$%&'*+-.^_`|~";
  private static final List<String> RESERVED =
      Arrays.asList(
          "host",
          "content-type",
          "content-length",
          "connection",
          "transfer-encoding",
          "expect",
          "x-caller-name",
          "authorization",
          "keep-alive",
          "upgrade",
          "trailer",
          "via",
          "origin",
          "content-transfer-encoding",
          "access-control-request-headers",
          "access-control-request-method");

  private RequestHeaders() {}

  static Map<String, String> build(String username, String password, Map<String, String> custom) {
    Map<String, String> headers = new LinkedHashMap<>();
    for (Map.Entry<String, String> header : custom.entrySet()) {
      headers.put(checkName(header.getKey()), checkValue(header.getValue()));
    }
    if (username != null && username.indexOf(':') >= 0) {
      throw new TefIPValidationException("username must not contain \":\"");
    }
    if (isPresent(username) && isPresent(password)) {
      headers.put("Authorization", basic(username, password));
    }
    return Collections.unmodifiableMap(headers);
  }

  private static String basic(String username, String password) {
    byte[] pair = (username + ":" + password).getBytes(StandardCharsets.UTF_8);
    return "Basic " + Base64.getEncoder().encodeToString(pair);
  }

  private static boolean isPresent(String credential) {
    return credential != null && !credential.isEmpty();
  }

  private static String checkName(String name) {
    if (name == null || name.isEmpty() || !isToken(name)) {
      throw new TefIPValidationException("header names must be HTTP tokens");
    }
    if (RESERVED.contains(name.toLowerCase(Locale.ROOT))) {
      throw new TefIPValidationException("header " + name + " is set by the SDK or the transport");
    }
    return name;
  }

  private static String checkValue(String value) {
    if (value == null || !isPrintableAscii(value)) {
      throw new TefIPValidationException("header values must be printable ASCII");
    }
    return value;
  }

  private static boolean isToken(String name) {
    for (int index = 0; index < name.length(); index++) {
      char character = name.charAt(index);
      boolean letterOrDigit =
          (character >= 'a' && character <= 'z')
              || (character >= 'A' && character <= 'Z')
              || (character >= '0' && character <= '9');
      if (!letterOrDigit && TOKEN_SYMBOLS.indexOf(character) < 0) {
        return false;
      }
    }
    return true;
  }

  private static boolean isPrintableAscii(String value) {
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (character < ' ' || character > '~') {
        return false;
      }
    }
    return true;
  }
}
