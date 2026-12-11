package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.time.Duration;

final class TimeLimit {

  private static final Duration SHORTEST = Duration.ofMillis(1);
  private static final Duration LONGEST = Duration.ofMillis(Integer.MAX_VALUE);

  private TimeLimit() {}

  static Duration check(Duration value, String field) {
    if (value == null) {
      throw new TefIPValidationException(field + " is required");
    }
    if (value.compareTo(SHORTEST) < 0 || value.compareTo(LONGEST) > 0) {
      throw new TefIPValidationException(
          field + " must be at least 1 millisecond and at most 2147483647 milliseconds");
    }
    return value;
  }

  static String describe(Duration limit) {
    return BigDecimal.valueOf(limit.toMillis(), 3).stripTrailingZeros().toPlainString();
  }
}
