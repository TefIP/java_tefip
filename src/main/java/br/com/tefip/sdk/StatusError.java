package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class StatusError {

  private static final int REQUEST_TIMEOUT = 408;
  private static final int TERMINAL_BUSY = 503;
  private static final int FIRST_SERVER_ERROR = 500;
  private static final int LONGEST_TEXT_MESSAGE = 200;
  private static final BigDecimal BUSY_CODE = new BigDecimal(TERMINAL_BUSY);
  private static final Object NOT_JSON = new Object();

  private StatusError() {}

  static TefIPRequestException from(int status, byte[] body, boolean movesMoney) {
    String text = new String(body, StandardCharsets.UTF_8);
    Object root = parse(text);
    boolean busy = status == TERMINAL_BUSY && isBusyBody(root);
    boolean mayHaveRun = !busy && (status == REQUEST_TIMEOUT || status >= FIRST_SERVER_ERROR);
    return new TefIPRequestException(
        messageOf(status, text, root), status, text, movesMoney && mayHaveRun, busy);
  }

  private static boolean isBusyBody(Object root) {
    if (!(root instanceof Map)) {
      return false;
    }
    Map<?, ?> body = (Map<?, ?>) root;
    return BUSY_CODE.equals(body.get("code")) && body.get("message") instanceof String;
  }

  private static String messageOf(int status, String text, Object root) {
    String fallback = "HTTP " + status;
    if (root instanceof Map && ((Map<?, ?>) root).get("message") instanceof String) {
      return (String) ((Map<?, ?>) root).get("message");
    }
    if (root != NOT_JSON) {
      return fallback;
    }
    String trimmed = text.trim();
    if (trimmed.isEmpty()) {
      return fallback;
    }
    return trimmed.length() > LONGEST_TEXT_MESSAGE
        ? trimmed.substring(0, LONGEST_TEXT_MESSAGE)
        : trimmed;
  }

  private static Object parse(String text) {
    try {
      return JsonParser.parse(text);
    } catch (JsonSyntaxException exception) {
      return NOT_JSON;
    }
  }
}
