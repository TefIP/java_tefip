package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CallerNameTest {

  @Test
  void acceptsLettersDigitsSpaceDotUnderscoreAndHyphen() {
    assertEquals("Caixa 1.a_b-c", CallerName.check("Caixa 1.a_b-c"));
  }

  @Test
  void acceptsSixtyFourCharacters() {
    String name = repeat('a', 64);

    assertEquals(name, CallerName.check(name));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "Caixa\n1",
        "Caixa 1\n",
        "Caixa\r\nX-Other: 1",
        "Balcão",
        "Caixa\t1",
        "Caixa:1"
      })
  void refusesACallerNameTheHeaderCannotCarry(String callerName) {
    TefIPValidationException exception =
        assertThrows(TefIPValidationException.class, () -> CallerName.check(callerName));

    assertEquals(
        "callerName must be 1 to 64 characters of A-Z a-z 0-9 space . _ -", exception.getMessage());
  }

  @Test
  void refusesSixtyFiveCharacters() {
    assertThrows(TefIPValidationException.class, () -> CallerName.check(repeat('a', 65)));
  }

  private static String repeat(char character, int count) {
    StringBuilder text = new StringBuilder();
    for (int index = 0; index < count; index++) {
      text.append(character);
    }
    return text.toString();
  }
}
