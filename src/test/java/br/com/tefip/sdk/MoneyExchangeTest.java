package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.security.NetworkSecurityPolicy;
import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.LocalServer;
import br.com.tefip.sdk.testing.RawAnswers;
import br.com.tefip.sdk.testing.RawServer;
import br.com.tefip.sdk.testing.RecordedRequest;
import br.com.tefip.sdk.testing.TransactionFixtures;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MoneyExchangeTest {

  private final LocalServer server = LocalServer.start();

  @AfterEach
  void stopTheServer() {
    server.close();
  }

  @Test
  void sendsTheChargeOverItsOwnConnection() {
    server.on("/transaction", server.reply(200, TransactionFixtures.RESPONSE));

    client(server.baseUrl()).transaction().post(pix());

    RecordedRequest request = server.onlyRequest();
    assertNull(request.header("User-Agent"));
    assertEquals("close", request.header("Connection"));
    assertEquals(String.valueOf(request.body().length), request.header("Content-Length"));
  }

  @Test
  void sendsTheReversalOverItsOwnConnectionWithAnEmptyBody() {
    server.on("/transaction/PDV-1/reversal", server.reply(200, TransactionFixtures.RESPONSE));

    client(server.baseUrl()).reversal().post(TransactionFixtures.REFERENCE_ID);

    RecordedRequest request = server.onlyRequest();
    assertNull(request.header("User-Agent"));
    assertEquals("0", request.header("Content-Length"));
    assertEquals(0, request.body().length);
  }

  @Test
  void readsTheMessageOfARefusedChargeWithoutSendingAgain() {
    server.on("/transaction", server.unauthorized());

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class, () -> client(server.baseUrl()).transaction().post(pix()));

    assertEquals(401, exception.getStatusCode());
    assertEquals("Unauthorized", exception.getMessage());
    assertFalse(exception.isOutcomeUnknown());
    assertEquals(1, server.requests().size());
  }

  @Test
  void reportsAChargeToAClosedPortAsNotSent() {
    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () -> client("http://127.0.0.1:1").transaction().post(pix()));

    assertFalse(exception.isOutcomeUnknown());
    assertEquals(TefIPRequestException.NO_STATUS, exception.getStatusCode());
  }

  @Test
  void tellsTheCustomTransportWhichCallsMoveMoney() {
    FakeTransport transport =
        FakeTransport.replying(200, TransactionFixtures.RESPONSE)
            .thenReply(200, TransactionFixtures.RESPONSE)
            .thenReply(200, TransactionFixtures.RECORD);
    TefIPClient client = clientOver(transport);

    client.transaction().post(pix());
    client.reversal().post(TransactionFixtures.REFERENCE_ID);
    client.transaction().get(TransactionFixtures.REFERENCE_ID);

    assertTrue(transport.requests().get(0).isMoneyCall());
    assertTrue(transport.requests().get(1).isMoneyCall());
    assertFalse(transport.requests().get(2).isMoneyCall());
  }

  static Stream<String> brokenAnswers() {
    return Stream.of(
        RawAnswers.TRUNCATED_CHARGE,
        RawAnswers.INVALID_STATUS_LINE,
        RawAnswers.NOT_HTTP,
        RawAnswers.HUGE_LENGTH,
        RawAnswers.CONFLICTING_LENGTHS,
        RawAnswers.UNKNOWN_TRANSFER_CODING,
        RawAnswers.LENGTH_AND_CHUNKED,
        RawAnswers.TWO_TRANSFER_CODINGS,
        RawAnswers.UNKNOWN_VERSION,
        RawAnswers.SIGNED_LENGTH,
        RawAnswers.SIGNED_CHUNK_SIZE,
        RawAnswers.SIGNED_LAST_CHUNK,
        RawAnswers.CONFLICTING_INTERIM_FRAMING);
  }

  @ParameterizedTest
  @MethodSource("brokenAnswers")
  void reportsABrokenAnswerToAChargeAsUnknown(String answer) {
    try (RawServer raw = RawServer.answering(answer)) {
      TefIPException exception =
          assertTimeoutPreemptively(
              Duration.ofSeconds(5),
              () ->
                  assertThrows(
                      TefIPException.class, () -> client(raw.baseUrl()).transaction().post(pix())));

      assertTrue(exception.isOutcomeUnknown());
      assertEquals(1, raw.requests());
    }
  }

  static Stream<String> zeroPaddedAnswers() {
    return Stream.of(RawAnswers.ZERO_PADDED_LENGTH, RawAnswers.ZERO_PADDED_CHUNK_SIZE);
  }

  @ParameterizedTest
  @MethodSource("zeroPaddedAnswers")
  void readsAChargeWhoseBodySizeIsZeroPadded(String answer) {
    try (RawServer raw = RawServer.answering(answer)) {
      TransactionResponse response = client(raw.baseUrl()).transaction().post(pix());

      assertTrue(response.getNsu().isPresent());
    }
  }

  @AfterEach
  void permitAllCleartext() {
    NetworkSecurityPolicy.permitAllCleartext();
  }

  @Test
  void neverSendsAPlainChargeWhenAndroidDeniesCleartextToTheHost() {
    try (RawServer raw = RawServer.answering(RawAnswers.STATUS_OK)) {
      NetworkSecurityPolicy.denyCleartextTo("127.0.0.1");

      assertRefusedBeforeSending(raw);
    }
  }

  @Test
  void asksAndroidAboutTheBareIpv6Address() {
    try (RawServer raw = RawServer.answeringOnIpv6Loopback(RawAnswers.STATUS_OK)) {
      NetworkSecurityPolicy.denyCleartextTo("::1");

      assertRefusedBeforeSending(raw);
    }
  }

  @Test
  void sendsAPlainChargeWhenAndroidDeniesCleartextOnlyToAnotherHost() {
    server.on("/transaction", server.reply(200, TransactionFixtures.RESPONSE));
    NetworkSecurityPolicy.denyCleartextTo("terminal.example");

    client(server.baseUrl()).transaction().post(pix());

    assertEquals(1, server.requests().size());
  }

  @Test
  void closesTheConnectionOfAQueryThatFails() throws InterruptedException {
    try (RawServer raw = RawServer.answeringAndKeepingTheConnection(RawAnswers.STATUS_BELOW_100)) {
      assertThrows(TefIPRequestException.class, () -> client(raw.baseUrl()).status().get());

      assertTrue(raw.clientClosedWithin(3));
    }
  }

  @Test
  void refusesAnInvalidStatusLineOnAQuery() {
    try (RawServer raw = RawServer.answering(RawAnswers.INVALID_STATUS_LINE)) {
      TefIPRequestException exception =
          assertThrows(TefIPRequestException.class, () -> client(raw.baseUrl()).status().get());

      assertEquals(TefIPRequestException.NO_STATUS, exception.getStatusCode());
    }
  }

  private static void assertRefusedBeforeSending(RawServer raw) {
    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class, () -> client(raw.baseUrl()).transaction().post(pix()));

    assertFalse(exception.isOutcomeUnknown());
    assertEquals(0, raw.requests());
  }

  private static TefIPClient client(String baseUrl) {
    return TefIPClient.builder()
        .baseUrl(baseUrl)
        .credentials(DeviceFixtures.USERNAME, DeviceFixtures.PASSWORD)
        .build();
  }

  private static TefIPClient clientOver(FakeTransport transport) {
    return TefIPClient.builder()
        .baseUrl("http://127.0.0.1:9")
        .credentials(DeviceFixtures.USERNAME, DeviceFixtures.PASSWORD)
        .transport(transport)
        .build();
  }

  private static TransactionRequest pix() {
    return TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"))
        .referenceId(TransactionFixtures.REFERENCE_ID)
        .build();
  }
}
