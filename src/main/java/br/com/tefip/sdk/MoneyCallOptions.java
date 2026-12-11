package br.com.tefip.sdk;

import java.time.Duration;
import java.util.Optional;

/**
 * Options of a charge or a reversal. Neither call uses the client timeout: without a timeout here,
 * the SDK waits for the terminal without limit, because the customer may still be paying.
 */
public final class MoneyCallOptions {

  private static final MoneyCallOptions NONE = new MoneyCallOptions(null, null);

  private final String callerName;
  private final Duration timeout;

  private MoneyCallOptions(String callerName, Duration timeout) {
    this.callerName = callerName;
    this.timeout = timeout;
  }

  /**
   * No caller name and no timeout.
   *
   * @return the empty options
   */
  public static MoneyCallOptions none() {
    return NONE;
  }

  /**
   * Names who asked for the call, sent as {@code X-Caller-Name} and stored with the transaction.
   *
   * @param callerName 1 to 64 characters of {@code A-Z a-z 0-9}, space, {@code .}, {@code _} or
   *     {@code -}
   * @return options with the caller name
   */
  public static MoneyCallOptions callerName(String callerName) {
    return NONE.withCallerName(callerName);
  }

  /**
   * Limits the whole exchange.
   *
   * @param timeout from 1 millisecond to {@link Integer#MAX_VALUE} milliseconds
   * @return options with the timeout
   */
  public static MoneyCallOptions timeout(Duration timeout) {
    return NONE.withTimeout(timeout);
  }

  public MoneyCallOptions withCallerName(String name) {
    return new MoneyCallOptions(CallerName.check(name), timeout);
  }

  public MoneyCallOptions withTimeout(Duration limit) {
    return new MoneyCallOptions(callerName, TimeLimit.check(limit, "timeout"));
  }

  public Optional<String> getCallerName() {
    return Optional.ofNullable(callerName);
  }

  public Optional<Duration> getTimeout() {
    return Optional.ofNullable(timeout);
  }

  Call applyTo(Call call) {
    return call.withHeader("X-Caller-Name", callerName);
  }

  @Override
  public String toString() {
    return ModelText.of("MoneyCallOptions")
        .add("callerName", callerName)
        .add("timeout", timeout)
        .toString();
  }
}
