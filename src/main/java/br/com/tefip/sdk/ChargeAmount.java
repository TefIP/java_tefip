package br.com.tefip.sdk;

import java.math.BigDecimal;

final class ChargeAmount {

  private static final BigDecimal LIMIT = new BigDecimal("100000000000");
  private static final int MAX_DECIMALS = 2;

  private ChargeAmount() {}

  static BigDecimal check(BigDecimal value, String field) {
    boolean positive = value.signum() > 0;
    boolean belowLimit = value.compareTo(LIMIT) < 0;
    boolean hasCentsOnly = value.stripTrailingZeros().scale() <= MAX_DECIMALS;
    if (positive && belowLimit && hasCentsOnly) {
      return value;
    }
    throw new TefIPValidationException(
        field + " must be a positive BRL amount below 100000000000 with at most 2 decimals");
  }
}
