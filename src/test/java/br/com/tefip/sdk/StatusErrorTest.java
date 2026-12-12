package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.Json;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StatusErrorTest {

  @Test
  void usesTheMessageOfAJsonBody() {
    TefIPRequestException exception = error(409, DeviceFixtures.CONFLICT_ERROR, false);

    assertEquals("Já existe uma venda ativa!", exception.getMessage());
    assertEquals(409, exception.getStatusCode());
    assertEquals(DeviceFixtures.CONFLICT_ERROR, exception.getResponseBody());
  }

  @Test
  void usesTheStatusForJsonWithoutAMessage() {
    assertEquals("HTTP 418", error(418, Json.of("{'error':'x'}"), false).getMessage());
    assertEquals("HTTP 400", error(400, Json.of("{'message':1}"), false).getMessage());
    assertEquals("HTTP 400", error(400, "[]", false).getMessage());
  }

  @Test
  void usesTheTrimmedTextOfAPlainBody() {
    assertEquals("Unauthorized", error(401, "  Unauthorized\n", false).getMessage());
  }

  @Test
  void cutsALongPlainBodyAtTwoHundredCharacters() {
    StringBuilder body = new StringBuilder();
    for (int index = 0; index < 300; index++) {
      body.append('x');
    }

    assertEquals(200, error(502, body.toString(), false).getMessage().length());
  }

  @Test
  void usesTheStatusForAnEmptyBody() {
    assertEquals("HTTP 500", error(500, "   ", false).getMessage());
  }

  @ParameterizedTest
  @ValueSource(ints = {100, 199, 301, 303, 408, 500, 502, 504, 599, 600})
  void leavesTheOutcomeOfAMoneyCallUnknownWhenTheTerminalMayHaveRunIt(int status) {
    assertTrue(error(status, "", true).isOutcomeUnknown());
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 409, 499})
  void knowsTheOutcomeOfAMoneyCallTheTerminalRefused(int status) {
    assertFalse(error(status, "", true).isOutcomeUnknown());
  }

  @Test
  void knowsTheOutcomeWhenTheTerminalIsBusy() {
    TefIPRequestException exception = error(503, DeviceFixtures.BUSY_ERROR, true);

    assertFalse(exception.isOutcomeUnknown());
    assertTrue(exception.isTerminalBusy());
    assertEquals(
        "Aplicativo ocupado realizando outra operação, tente mais tarde!", exception.getMessage());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Service Unavailable",
        "{'code':'503','message':'ocupado'}",
        "{'code':503}",
        "{'code':503.5,'message':'ocupado'}",
        "{'code':500,'message':'ocupado'}",
        ""
      })
  void leavesTheOutcomeUnknownForAnotherServiceUnavailable(String body) {
    TefIPRequestException exception = error(503, Json.of(body), true);

    assertTrue(exception.isOutcomeUnknown());
    assertFalse(exception.isTerminalBusy());
  }

  @Test
  void knowsTheOutcomeOfAnyCallThatMovesNoMoney() {
    assertFalse(error(500, "", false).isOutcomeUnknown());
  }

  private static TefIPRequestException error(int status, String body, boolean movesMoney) {
    return StatusError.from(status, body.getBytes(StandardCharsets.UTF_8), movesMoney);
  }
}
