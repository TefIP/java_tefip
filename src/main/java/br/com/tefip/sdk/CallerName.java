package br.com.tefip.sdk;

import java.util.regex.Pattern;

final class CallerName {

  private static final Pattern SHAPE = Pattern.compile("[A-Za-z0-9 ._-]{1,64}");

  private CallerName() {}

  static String check(String callerName) {
    if (callerName == null || !SHAPE.matcher(callerName).matches()) {
      throw new TefIPValidationException(
          "callerName must be 1 to 64 characters of A-Z a-z 0-9 space . _ -");
    }
    return callerName;
  }
}
