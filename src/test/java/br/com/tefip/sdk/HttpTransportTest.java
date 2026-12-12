package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.Json;
import br.com.tefip.sdk.testing.LocalServer;
import br.com.tefip.sdk.testing.RecordedRequest;
import br.com.tefip.sdk.testing.TransactionFixtures;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpTransportTest {

  private final LocalServer server = LocalServer.start();

  @AfterEach
  void stopTheServer() {
    server.close();
    Thread.interrupted();
  }

  @Test
  void sendsTheChargeAsJsonWithItsHeaders() {
    server.on("/transaction", server.reply(200, TransactionFixtures.RESPONSE));

    TransactionResponse response =
        client()
            .transaction()
            .post(pix(), MoneyCallOptions.callerName(TransactionFixtures.CALLER_NAME));

    RecordedRequest request = server.onlyRequest();
    assertEquals("POST", request.method());
    assertEquals("/transaction", request.target());
    assertEquals("application/json", request.header("Content-Type"));
    assertEquals(DeviceFixtures.BASIC_AUTH, request.header("Authorization"));
    assertEquals(TransactionFixtures.CALLER_NAME, request.header("X-Caller-Name"));
    assertEquals(String.valueOf(request.body().length), request.header("Content-Length"));
    assertEquals(
        Json.of(
            "{'tPag':'17','amount':10.50,'installments':1,'installmentType':'single','referenceId':'PDV-1'}"),
        request.bodyText());
    assertEquals("123456", response.getNsu().get());
  }

  @Test
  void sendsTheChargeOnlyOnceWhenTheConnectionDropsAfterTheBody() {
    server.on("/transaction", server.dropAfterBody());

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client().transaction().post(pix()));

    assertEquals(1, server.requests().size());
    assertTrue(exception.isOutcomeUnknown());
    assertEquals(TefIPRequestException.NO_STATUS, exception.getStatusCode());
  }

  @Test
  void sendsTheReversalOnlyOnceWhenTheConnectionDropsAfterTheRequest() {
    server.on("/transaction/PDV-1/reversal", server.dropAfterBody());

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () -> client().reversal().post(TransactionFixtures.REFERENCE_ID));

    assertEquals(1, server.requests().size());
    assertEquals("0", server.onlyRequest().header("Content-Length"));
    assertTrue(exception.isOutcomeUnknown());
  }

  @Test
  void stopsWaitingForAChargeWhenTheThreadIsInterrupted() throws InterruptedException {
    server.on("/transaction", server.hang());
    Thread caller = Thread.currentThread();
    Thread interrupter = new Thread(() -> interruptLater(caller));
    interrupter.start();

    TefIPRequestException exception =
        assertTimeoutPreemptivelyOnThisThread(() -> client().transaction().post(pix()));

    boolean interrupted = Thread.interrupted();
    interrupter.join();
    assertTrue(interrupted);
    assertTrue(exception.isOutcomeUnknown());
    assertEquals("The request was interrupted", exception.getMessage());
    assertEquals(1, server.requests().size());
  }

  @Test
  void sendsNothingWhenTheThreadIsAlreadyInterrupted() {
    server.on("/transaction", server.reply(200, TransactionFixtures.RESPONSE));
    Thread.currentThread().interrupt();

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client().transaction().post(pix()));

    assertFalse(exception.isOutcomeUnknown());
    assertTrue(server.requests().isEmpty());
  }

  @Test
  void limitsTheWholeExchangeAndNotEachRead() {
    server.on("/status", server.trickle(40, 100));

    TefIPRequestException exception =
        assertTimeoutPreemptively(
            Duration.ofSeconds(3),
            () ->
                assertThrows(
                    TefIPRequestException.class,
                    () -> client().status().get(Duration.ofMillis(800))));

    assertEquals("The request timed out after 0.8 seconds", exception.getMessage());
  }

  @Test
  void readsTheRefusalOfTheCredentials() {
    server.on("/status", server.unauthorized());

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client().status().get());

    assertEquals(401, exception.getStatusCode());
    assertEquals("Unauthorized", exception.getMessage());
  }

  @Test
  void sendsAQueueOrderOnlyOnceWhenTheConnectionDropsAfterTheBody() {
    server.on("/card", server.dropAfterBody());

    assertThrows(
        TefIPRequestException.class,
        () ->
            client()
                .card()
                .post(
                    CardRequest.payment(
                        TransactionFixtures.REFERENCE_ID,
                        CardPayment.builder(new BigDecimal("10.50")).build())));

    assertEquals(1, server.requests().size());
  }

  @Test
  void readsTheErrorBodyOfTheTerminal() {
    server.on("/transaction", server.reply(503, DeviceFixtures.BUSY_ERROR));

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client().transaction().post(pix()));

    assertTrue(exception.isTerminalBusy());
    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void closesTheConnectionAfterEachCall() {
    server.on("/status", server.reply(200, DeviceFixtures.STATUS));
    TefIPClient client = client();

    client.status().get();
    client.status().get();

    RecordedRequest first = server.requests().get(0);
    RecordedRequest second = server.requests().get(1);
    assertEquals("close", first.header("Connection"));
    assertNotEquals(first.clientPort(), second.clientPort());
  }

  @Test
  void doesNotFollowARedirect() {
    server.on("/transaction", server.redirect("/elsewhere"));

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client().transaction().post(pix()));

    assertEquals(302, exception.getStatusCode());
    assertEquals(1, server.requests().size());
  }

  @Test
  void sendsAGetWithoutABody() {
    server.on("/status", server.reply(200, DeviceFixtures.STATUS));

    client().status().get();

    RecordedRequest request = server.onlyRequest();
    assertEquals("GET", request.method());
    assertNull(request.header("Content-Type"));
    assertEquals(0, request.body().length);
  }

  @Test
  void sendsAPatchOverItsOwnConnection() throws IOException {
    server.on("/sale/item/ITEM-1", server.reply(200, "{\"ok\":true}"));

    TransportResponse response = new HttpUrlConnectionTransport().send(patch("/sale/item/ITEM-1"));

    RecordedRequest request = server.onlyRequest();
    assertEquals("PATCH", request.method());
    assertEquals("/sale/item/ITEM-1?x=%C3%A7", request.target());
    assertEquals("application/json", request.header("Content-Type"));
    assertEquals("close", request.header("Connection"));
    assertEquals(DeviceFixtures.BASIC_AUTH, request.header("Authorization"));
    assertEquals("{\"quantity\":2}", request.bodyText());
    assertEquals(200, response.getStatusCode());
    assertEquals("{\"ok\":true}", text(response.getBody()));
  }

  @Test
  void readsAChunkedAnswerToAPatch() throws IOException {
    server.on(
        "/sale/item/ITEM-1", server.replyChunked(404, "{\"message\":\"Item não encontrado\"}"));

    TransportResponse response = new HttpUrlConnectionTransport().send(patch("/sale/item/ITEM-1"));

    assertEquals(404, response.getStatusCode());
    assertEquals("{\"message\":\"Item não encontrado\"}", text(response.getBody()));
  }

  @Test
  void reportsAPatchToAClosedPortAsAFailure() {
    String closedPort = "http://127.0.0.1:1";
    TransportRequest request =
        new TransportRequest(
            "PATCH",
            closedPort + "/sale",
            Collections.<String, String>emptyMap(),
            new byte[0],
            null,
            null,
            false,
            false);

    assertThrows(IOException.class, () -> new HttpUrlConnectionTransport().send(request));
  }

  private TransportRequest patch(String path) {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("Authorization", DeviceFixtures.BASIC_AUTH);
    return new TransportRequest(
        "PATCH",
        server.baseUrl() + path + "?x=%C3%A7",
        headers,
        "{\"quantity\":2}".getBytes(StandardCharsets.UTF_8),
        "application/json",
        Duration.ofSeconds(5),
        false,
        false);
  }

  private TefIPClient client() {
    return TefIPClient.builder()
        .baseUrl(server.baseUrl())
        .credentials(DeviceFixtures.USERNAME, DeviceFixtures.PASSWORD)
        .build();
  }

  private static TransactionRequest pix() {
    return TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"))
        .referenceId(TransactionFixtures.REFERENCE_ID)
        .build();
  }

  private static TefIPRequestException assertTimeoutPreemptivelyOnThisThread(Runnable call) {
    long started = System.nanoTime();
    TefIPRequestException exception = assertThrows(TefIPRequestException.class, call::run);
    assertTrue(Duration.ofNanos(System.nanoTime() - started).compareTo(Duration.ofSeconds(5)) < 0);
    return exception;
  }

  private static void interruptLater(Thread caller) {
    try {
      Thread.sleep(500);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
    caller.interrupt();
  }

  private static String text(InputStream body) throws IOException {
    ByteArrayOutputStream copy = new ByteArrayOutputStream();
    byte[] buffer = new byte[1024];
    int count;
    while ((count = body.read(buffer)) > 0) {
      copy.write(buffer, 0, count);
    }
    return new String(copy.toByteArray(), StandardCharsets.UTF_8);
  }
}
