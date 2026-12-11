package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TimeLimitTest {

  @Test
  void returnsAPositiveTimeout() {
    Duration timeout = Duration.ofSeconds(30);

    assertSame(timeout, TimeLimit.check(timeout, "timeout"));
  }

  @Test
  void acceptsTheLongestTimeoutAConnectionTakes() {
    Duration longest = Duration.ofMillis(Integer.MAX_VALUE);

    assertSame(longest, TimeLimit.check(longest, "timeout"));
  }

  @ParameterizedTest
  @ValueSource(longs = {0, -1, Integer.MAX_VALUE + 1L})
  void refusesATimeoutOutsideTheRange(long millis) {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class,
            () -> TimeLimit.check(Duration.ofMillis(millis), "timeout"));

    assertEquals(
        "timeout must be at least 1 millisecond and at most 2147483647 milliseconds",
        exception.getMessage());
  }

  @Test
  void refusesAMissingTimeout() {
    TefIPValidationException exception =
        assertThrows(TefIPValidationException.class, () -> TimeLimit.check(null, "timeout"));

    assertEquals("timeout is required", exception.getMessage());
  }

  @Test
  void refusesATimeoutShorterThanOneMillisecond() {
    assertThrows(
        TefIPValidationException.class,
        () -> TimeLimit.check(Duration.ofNanos(999_999), "timeout"));
  }

  @Test
  void describesTheTimeoutInSecondsWithADotUnderAnyLocale() {
    Locale previous = Locale.getDefault();
    Locale.setDefault(new Locale("pt", "BR"));
    try {
      assertEquals("0.1", TimeLimit.describe(Duration.ofMillis(100)));
      assertEquals("30", TimeLimit.describe(Duration.ofSeconds(30)));
      assertEquals("1.25", TimeLimit.describe(Duration.ofMillis(1250)));
    } finally {
      Locale.setDefault(previous);
    }
  }
}
