package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ChargeAmountTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "10.15",
        "0.30",
        "123456789.12",
        "0.01",
        "300",
        "10.50",
        "10.500",
        "99999999999.99",
        "1E+2"
      })
  void returnsTheAmountUnchanged(String amount) {
    BigDecimal value = new BigDecimal(amount);

    assertSame(value, ChargeAmount.check(value, "amount"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"2.665", "10.001", "0", "0.00", "-1", "0.000000001", "100000000000", "1E+11"})
  void refusesAnAmountThatCannotBeCharged(String amount) {
    BigDecimal value = new BigDecimal(amount);

    assertThrows(TefIPValidationException.class, () -> ChargeAmount.check(value, "amount"));
  }

  @Test
  void namesTheFieldAndTheExpectedShapeWithoutTheReceivedValue() {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class,
            () -> ChargeAmount.check(new BigDecimal("10.001"), "payload.amount"));

    assertEquals(
        "payload.amount must be a positive BRL amount below 100000000000 with at most 2 decimals",
        exception.getMessage());
    assertFalse(exception.isOutcomeUnknown());
  }
}
