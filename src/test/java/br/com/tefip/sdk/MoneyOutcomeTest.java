package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import br.com.tefip.sdk.testing.TransactionFixtures;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MoneyOutcomeTest {

  @AfterEach
  void clearTheInterruptFlag() {
    Thread.interrupted();
  }

  static Stream<Arguments> moneyCalls() {
    Consumer<TefIPClient> charge =
        client ->
            client
                .transaction()
                .post(
                    TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"))
                        .build());
    Consumer<TefIPClient> reversal =
        client -> client.reversal().post(TransactionFixtures.REFERENCE_ID);
    return Stream.of(Arguments.of("charge", charge), Arguments.of("reversal", reversal));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenTheExchangeFails(String name, Consumer<TefIPClient> call) {
    assertUnknownRequestFailure(FakeTransport.failing(new IOException("Connection reset")), call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenTheExchangeTimesOut(String name, Consumer<TefIPClient> call) {
    assertUnknownRequestFailure(FakeTransport.failing(new SocketTimeoutException()), call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenTheExchangeIsInterrupted(
      String name, Consumer<TefIPClient> call) {
    assertUnknownRequestFailure(FakeTransport.failing(new InterruptedIOException()), call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenTheSuccessBodyCannotBeRead(
      String name, Consumer<TefIPClient> call) {
    FakeTransport transport =
        new FakeTransport().thenFailWhileReadingBody(200, new IOException("Premature EOF"));

    assertUnknownRequestFailure(transport, call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenTheSuccessBodyIsNotJson(String name, Consumer<TefIPClient> call) {
    assertUnknownShape(FakeTransport.replying(200, "<html>ok</html>"), call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenTheSuccessBodyHasNoTransaction(
      String name, Consumer<TefIPClient> call) {
    assertUnknownShape(FakeTransport.replying(200, "{}"), call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownWhenAFieldHasTheWrongType(String name, Consumer<TefIPClient> call) {
    String numericNsu = TransactionFixtures.RESPONSE.replace("\"123456\"", "123456");

    assertUnknownShape(FakeTransport.replying(200, numericNsu), call);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownForAServerError(String name, Consumer<TefIPClient> call) {
    TefIPRequestException exception =
        assertRequestFailure(FakeTransport.replying(502, "Bad Gateway"), call);

    assertTrue(exception.isOutcomeUnknown());
    assertEquals(502, exception.getStatusCode());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void leavesTheOutcomeUnknownForAServiceUnavailableFromAProxy(
      String name, Consumer<TefIPClient> call) {
    TefIPRequestException exception =
        assertRequestFailure(FakeTransport.replying(503, "Service Unavailable"), call);

    assertTrue(exception.isOutcomeUnknown());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void knowsTheOutcomeWhenTheTerminalIsBusy(String name, Consumer<TefIPClient> call) {
    TefIPRequestException exception =
        assertRequestFailure(FakeTransport.replying(503, DeviceFixtures.BUSY_ERROR), call);

    assertFalse(exception.isOutcomeUnknown());
    assertTrue(exception.isTerminalBusy());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void knowsTheOutcomeWhenThePaymentIsRefused(String name, Consumer<TefIPClient> call) {
    TefIPRequestException exception =
        assertRequestFailure(FakeTransport.replying(403, DeviceFixtures.PAYMENT_ERROR), call);

    assertFalse(exception.isOutcomeUnknown());
    assertEquals("Transação negada", exception.getMessage());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("moneyCalls")
  void knowsTheOutcomeWhenTheCredentialsAreRefused(String name, Consumer<TefIPClient> call) {
    TefIPRequestException exception =
        assertRequestFailure(FakeTransport.replying(401, "Unauthorized"), call);

    assertFalse(exception.isOutcomeUnknown());
    assertEquals("Unauthorized", exception.getMessage());
  }

  @org.junit.jupiter.api.Test
  void knowsTheOutcomeOfAQueryThatFails() {
    FakeTransport transport = FakeTransport.failing(new IOException("Connection reset"));

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client(transport).status().get());

    assertFalse(exception.isOutcomeUnknown());
  }

  @org.junit.jupiter.api.Test
  void knowsTheOutcomeOfAQueryWithAnUnexpectedBody() {
    FakeTransport transport = FakeTransport.replying(200, Json.of("{'status':'ok'}"));

    TefIPUnexpectedResponseException exception =
        assertThrows(
            TefIPUnexpectedResponseException.class, () -> client(transport).status().get());

    assertFalse(exception.isOutcomeUnknown());
    assertEquals(
        "Unexpected response from the terminal: uptimeSeconds is missing", exception.getMessage());
  }

  private static void assertUnknownRequestFailure(
      FakeTransport transport, Consumer<TefIPClient> call) {
    TefIPRequestException exception = assertRequestFailure(transport, call);

    assertTrue(exception.isOutcomeUnknown());
    assertEquals(TefIPRequestException.NO_STATUS, exception.getStatusCode());
  }

  private static TefIPRequestException assertRequestFailure(
      FakeTransport transport, Consumer<TefIPClient> call) {
    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> call.accept(client(transport)));
    assertEquals(1, transport.requests().size());
    return exception;
  }

  private static void assertUnknownShape(FakeTransport transport, Consumer<TefIPClient> call) {
    TefIPUnexpectedResponseException exception =
        assertThrows(TefIPUnexpectedResponseException.class, () -> call.accept(client(transport)));

    assertTrue(exception.isOutcomeUnknown());
    assertEquals(1, transport.requests().size());
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
