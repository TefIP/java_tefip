package br.com.tefip.sdk.endtoend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.endtoend.RealTerminal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RealTerminalTest {

  @ParameterizedTest
  @ValueSource(strings = {"http://127.0.0.1:9050", "http://localhost:9050/"})
  void refusesTheTefIPOfThisMachine(String url) {
    IllegalStateException exception =
        assertThrows(IllegalStateException.class, () -> RealTerminal.checked(url, false));

    assertTrue(exception.getMessage().contains("9050"));
  }

  @Test
  void acceptsAnotherLoopbackPort() {
    assertEquals("http://127.0.0.1:51234", RealTerminal.checked("http://127.0.0.1:51234", false));
  }

  @Test
  void acceptsTheTefIPOfThisMachineOnlyWhenAskedTo() {
    assertEquals("http://127.0.0.1:9050", RealTerminal.checked("http://127.0.0.1:9050", true));
  }
}
