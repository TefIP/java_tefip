package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.TransactionFixtures;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TefIPClientTest {

  @AfterEach
  void clearTheInterruptFlag() {
    Thread.interrupted();
  }

  @Test
  void callsTheTerminalOfThisMachineByDefault() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    TefIPClient.builder().transport(transport).build().status().get();

    TransportRequest request = transport.onlyRequest();
    assertEquals("GET", request.getMethod());
    assertEquals("http://127.0.0.1:9050/status", request.getUrl());
  }

  @Test
  void addsTheRouteAfterThePathOfTheBaseUrl() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    TefIPClient.builder()
        .baseUrl("https://relay.example.com/t/ABCDE12345/")
        .transport(transport)
        .build()
        .status()
        .get();

    assertEquals("https://relay.example.com/t/ABCDE12345/status", transport.onlyRequest().getUrl());
  }

  @Test
  void sendsBasicAuthWhenBothCredentialsAreSet() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    client(transport).status().get();

    assertEquals(
        DeviceFixtures.BASIC_AUTH, transport.onlyRequest().getHeaders().get("Authorization"));
  }

  @Test
  void sendsNoAuthorizationWithoutCredentials() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    TefIPClient.builder().transport(transport).build().status().get();

    assertNull(transport.onlyRequest().getHeaders().get("Authorization"));
  }

  @Test
  void keepsTheCredentialsOutOfToString() {
    TefIPClient client = client(new FakeTransport());

    String text = client.toString();

    assertFalse(text.contains(DeviceFixtures.PASSWORD));
    assertFalse(text.contains(DeviceFixtures.BASIC_AUTH.substring(6)));
    assertTrue(text.contains(DeviceFixtures.BASE_URL));
  }

  @Test
  void keepsTheHeaderValuesOutOfTheRequestText() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    client(transport).status().get();

    String text = transport.onlyRequest().toString();
    assertEquals("GET " + DeviceFixtures.BASE_URL + "/status", text);
  }

  @Test
  void sendsTheCustomHeaders() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    TefIPClient.builder().header("X-Store", "12").transport(transport).build().status().get();

    assertEquals("12", transport.onlyRequest().getHeaders().get("X-Store"));
  }

  @Test
  void refusesAHeaderTheSdkSets() {
    TefIPClient.Builder builder = TefIPClient.builder().header("Connection", "keep-alive");

    assertThrows(TefIPValidationException.class, builder::build);
  }

  @Test
  void refusesAnInvalidBaseUrlWhenItIsGiven() {
    TefIPClient.Builder builder = TefIPClient.builder();

    assertThrows(TefIPValidationException.class, () -> builder.baseUrl("127.0.0.1:9050"));
  }

  @Test
  void refusesAnInvalidClientTimeoutWhenItIsGiven() {
    TefIPClient.Builder builder = TefIPClient.builder();

    assertThrows(TefIPValidationException.class, () -> builder.timeout(Duration.ZERO));
  }

  @Test
  void appliesTheClientTimeoutToQueries() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    clientWithTimeout(transport).status().get();

    assertEquals(Optional.of(Duration.ofSeconds(30)), transport.onlyRequest().getTimeout());
  }

  @Test
  void letsTheCallTimeoutReplaceTheClientTimeout() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    clientWithTimeout(transport).status().get(Duration.ofSeconds(5));

    assertEquals(Optional.of(Duration.ofSeconds(5)), transport.onlyRequest().getTimeout());
  }

  @Test
  void sendsTheChargeWithoutTheClientTimeout() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    clientWithTimeout(transport).transaction().post(pix());

    assertEquals(Optional.empty(), transport.onlyRequest().getTimeout());
  }

  @Test
  void sendsTheChargeWithItsOwnTimeout() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    clientWithTimeout(transport)
        .transaction()
        .post(pix(), MoneyCallOptions.timeout(Duration.ofMinutes(3)));

    assertEquals(Optional.of(Duration.ofMinutes(3)), transport.onlyRequest().getTimeout());
  }

  @Test
  void sendsTheReversalWithoutTheClientTimeout() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    clientWithTimeout(transport).reversal().post(TransactionFixtures.REFERENCE_ID);

    assertEquals(Optional.empty(), transport.onlyRequest().getTimeout());
  }

  @Test
  void refusesAnInvalidCallTimeoutBeforeSending() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);
    TefIPClient client = client(transport);

    assertThrows(TefIPValidationException.class, () -> client.status().get(Duration.ofMillis(-1)));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void doesNotSendWhenTheThreadIsAlreadyInterrupted() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);
    TefIPClient client = client(transport);
    Thread.currentThread().interrupt();

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client.transaction().post(pix()));

    assertTrue(Thread.currentThread().isInterrupted());
    assertTrue(transport.requests().isEmpty());
    assertFalse(exception.isOutcomeUnknown());
    assertEquals(TefIPRequestException.NO_STATUS, exception.getStatusCode());
    assertEquals(
        "The request was not sent because the thread is interrupted", exception.getMessage());
  }

  @Test
  void reportsATimeoutWithTheLimit() {
    FakeTransport transport = FakeTransport.failing(new SocketTimeoutException("Read timed out"));

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class, () -> clientWithTimeout(transport).status().get());

    assertEquals("The request timed out after 30 seconds", exception.getMessage());
    assertEquals(-1, exception.getStatusCode());
    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void reportsAnInterruptionAndKeepsTheInterruptFlag() {
    FakeTransport transport = FakeTransport.failing(new InterruptedIOException("interrupted"));

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client(transport).status().get());

    assertEquals("The request was interrupted", exception.getMessage());
    assertTrue(Thread.currentThread().isInterrupted());
  }

  @Test
  void keepsTheTransportMessageOutOfTheException() {
    FakeTransport transport =
        FakeTransport.failing(new IOException("connect failed for " + DeviceFixtures.PASSWORD));

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client(transport).status().get());

    assertEquals("The request to the terminal failed with IOException", exception.getMessage());
    assertNull(exception.getCause());
  }

  @Test
  void reportsARuntimeFailureOfTheTransportAsARequestFailure() {
    TefIPTransport transport =
        request -> {
          throw new IllegalStateException("boom " + DeviceFixtures.PASSWORD);
        };

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () -> TefIPClient.builder().transport(transport).build().status().get());

    assertEquals(
        "The request to the terminal failed with IllegalStateException", exception.getMessage());
  }

  private static TransactionRequest pix() {
    return TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"))
        .referenceId(TransactionFixtures.REFERENCE_ID)
        .build();
  }

  private static TefIPClient client(TefIPTransport transport) {
    return TefIPClient.builder()
        .baseUrl(DeviceFixtures.BASE_URL)
        .credentials(DeviceFixtures.USERNAME, DeviceFixtures.PASSWORD)
        .transport(transport)
        .build();
  }

  private static TefIPClient clientWithTimeout(TefIPTransport transport) {
    return TefIPClient.builder()
        .baseUrl(DeviceFixtures.BASE_URL)
        .timeout(Duration.ofSeconds(30))
        .transport(transport)
        .build();
  }
}
