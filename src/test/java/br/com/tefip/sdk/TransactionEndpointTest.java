package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import br.com.tefip.sdk.testing.TransactionFixtures;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TransactionEndpointTest {

  @Test
  void postsTheChargeOnce() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    client(transport)
        .transaction()
        .post(pix(), MoneyCallOptions.callerName(TransactionFixtures.CALLER_NAME));

    TransportRequest request = transport.onlyRequest();
    assertEquals("POST", request.getMethod());
    assertEquals(DeviceFixtures.BASE_URL + "/transaction", request.getUrl());
    assertEquals(Optional.of("application/json"), request.getContentType());
    assertEquals(TransactionFixtures.CALLER_NAME, request.getHeaders().get("X-Caller-Name"));
    assertEquals(
        Json.of(
            "{'tPag':'17','amount':10.50,'installments':1,'installmentType':'single','referenceId':'PDV-1'}"),
        transport.onlyBodyText());
  }

  @Test
  void writesTheInstallmentsAndTheDetails() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);
    Map<String, Object> details = new LinkedHashMap<>();
    details.put("table", 12);
    TransactionRequest request =
        TransactionRequest.builder(TransactionType.CREDIT, new BigDecimal("300.00"))
            .installments(3)
            .installmentType(InstallmentType.SELLER)
            .details(details)
            .build();

    client(transport).transaction().post(request);

    assertEquals(
        Json.of(
            "{'tPag':'03','amount':300.00,'installments':3,'installmentType':'seller','details':{'table':12}}"),
        transport.onlyBodyText());
  }

  @Test
  void sendsNoCallerNameWhenNoneIsGiven() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    client(transport).transaction().post(pix());

    assertFalse(transport.onlyRequest().getHeaders().containsKey("X-Caller-Name"));
  }

  @Test
  void refusesACallerNameTheHeaderCannotCarry() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    assertThrows(
        TefIPValidationException.class, () -> MoneyCallOptions.callerName("Caixa\r\nX-Other: 1"));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void readsTheChargeResult() {
    FakeTransport transport =
        FakeTransport.replying(200, TransactionFixtures.RESPONSE_WITH_DETAILS);

    TransactionResponse response = client(transport).transaction().post(pix());

    assertEquals(Optional.of("000123"), response.getNsu());
    assertEquals(Optional.empty(), response.getCnpj());
    assertEquals(Optional.of("A1B2"), response.getCAut());
    assertEquals(Optional.of("01"), response.getTBand());
    assertEquals(Optional.of("03"), response.getTPag());
    assertEquals(Optional.empty(), response.getTxid());
    assertEquals(Optional.of("emulator"), response.getAcquirer());
    assertEquals(BigDecimal.valueOf(3), response.getDetails().get().get("installments"));
  }

  @Test
  void keepsTheDetailsOutOfTheResponseText() {
    FakeTransport transport =
        FakeTransport.replying(200, TransactionFixtures.RESPONSE_WITH_DETAILS);

    TransactionResponse response = client(transport).transaction().post(pix());

    assertFalse(response.toString().contains("authorizationCode"));
    assertTrue(response.toString().contains("000123"));
  }

  @Test
  void comparesResponsesByValue() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);
    TefIPClient client = client(transport);

    TransactionResponse first = client.transaction().post(pix());
    TransactionResponse second = client.transaction().post(pix());

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
  }

  @Test
  void keepsTheAmountAndTheReferenceOutOfTheRequestText() {
    assertEquals("TransactionRequest{type=PIX}", pix().toString());
  }

  @Test
  void refusesAReferenceIdThePathCannotCarry() {
    TransactionRequest.Builder builder =
        TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"));

    assertThrows(TefIPValidationException.class, () -> builder.referenceId("PDV 1"));
  }

  @Test
  void refusesAnAmountThatCannotBeCharged() {
    assertThrows(
        TefIPValidationException.class,
        () -> TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.001")));
  }

  @Test
  void refusesFewerThanOneInstallment() {
    TransactionRequest.Builder builder =
        TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"));

    assertThrows(TefIPValidationException.class, () -> builder.installments(0));
  }

  @Test
  void refusesAMissingType() {
    assertThrows(
        TefIPValidationException.class, () -> TransactionRequest.builder(null, BigDecimal.TEN));
  }

  @Test
  void readsOneTransactionByItsReference() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RECORD);

    TransactionRecord record =
        client(transport).transaction().get(TransactionFixtures.REFERENCE_ID);

    assertEquals("GET", transport.onlyRequest().getMethod());
    assertEquals(DeviceFixtures.BASE_URL + "/transaction/PDV-1", transport.onlyRequest().getUrl());
    assertEquals(Optional.of("PDV-1"), record.getReferenceId());
    assertEquals(PaymentMethod.PIX, record.getType());
    assertEquals(TransactionStatus.PAID, record.getTransactionStatus());
    assertEquals(InstallmentType.SINGLE, record.getInstallmentType());
    assertEquals(new BigDecimal("10.50"), record.getAmount());
    assertEquals(1, record.getInstallments());
    assertEquals(Optional.of(Instant.ofEpochSecond(1767323045)), record.getCreatedAt());
    assertEquals(Optional.empty(), record.getCancelledAt());
    assertEquals(Optional.of(TransactionOrigin.API), record.getChargeOrigin());
    assertEquals(Optional.of("Caixa 1"), record.getChargeIdentification());
    assertEquals(Optional.empty(), record.getReversalOrigin());
    assertEquals(
        Optional.of(Collections.singletonMap("table", BigDecimal.valueOf(12))),
        record.getPaymentDetails());
    assertEquals(Optional.empty(), record.getReversalDetails());
  }

  @Test
  void readsEveryTransaction() {
    FakeTransport transport =
        FakeTransport.replying(
            200,
            "[" + TransactionFixtures.RECORD + "," + TransactionFixtures.REVERSED_RECORD + "]");

    List<TransactionRecord> records = client(transport).transaction().getAll();

    assertEquals(DeviceFixtures.BASE_URL + "/transaction", transport.onlyRequest().getUrl());
    assertEquals(2, records.size());
    TransactionRecord reversed = records.get(1);
    assertEquals(Optional.empty(), reversed.getReferenceId());
    assertEquals(TransactionStatus.CANCELLED, reversed.getTransactionStatus());
    assertEquals(Optional.of(TransactionOrigin.TERMINAL), reversed.getChargeOrigin());
    assertEquals(Optional.of(TransactionOrigin.API), reversed.getReversalOrigin());
    assertEquals(Optional.of("Gerente"), reversed.getReversalIdentification());
    assertEquals(Optional.of(Instant.ofEpochSecond(1767323100)), reversed.getCancelledAt());
    assertEquals(Optional.empty(), reversed.getChargeIdentification());
  }

  @Test
  void keepsTheDetailsOutOfTheRecordText() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RECORD);

    TransactionRecord record =
        client(transport).transaction().get(TransactionFixtures.REFERENCE_ID);

    assertFalse(record.toString().contains("table"));
  }

  @Test
  void refusesAnUnknownPaymentMethodInARecord() {
    FakeTransport transport =
        FakeTransport.replying(200, TransactionFixtures.RECORD.replace("\"pix\"", "\"crypto\""));

    TefIPUnexpectedResponseException exception =
        assertThrows(
            TefIPUnexpectedResponseException.class,
            () -> client(transport).transaction().get(TransactionFixtures.REFERENCE_ID));

    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void refusesAReferenceThePathCannotCarryBeforeSending() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RECORD);

    assertThrows(TefIPValidationException.class, () -> client(transport).transaction().get("a/b"));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void postsTheReversalWithoutABody() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    client(transport)
        .reversal()
        .post(TransactionFixtures.REFERENCE_ID, MoneyCallOptions.callerName("Gerente"));

    TransportRequest request = transport.onlyRequest();
    assertEquals("POST", request.getMethod());
    assertEquals(DeviceFixtures.BASE_URL + "/transaction/PDV-1/reversal", request.getUrl());
    assertEquals(Optional.empty(), request.getBody());
    assertEquals(Optional.empty(), request.getContentType());
    assertEquals("Gerente", request.getHeaders().get("X-Caller-Name"));
  }

  @Test
  void refusesAReversalReferenceThePathCannotCarry() {
    FakeTransport transport = FakeTransport.replying(200, TransactionFixtures.RESPONSE);

    assertThrows(TefIPValidationException.class, () -> client(transport).reversal().post("PDV#1"));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void combinesTheCallerNameAndTheTimeout() {
    MoneyCallOptions options =
        MoneyCallOptions.callerName("Caixa 1").withTimeout(java.time.Duration.ofMinutes(2));

    assertEquals(Optional.of("Caixa 1"), options.getCallerName());
    assertEquals(Optional.of(java.time.Duration.ofMinutes(2)), options.getTimeout());
    assertEquals(Optional.empty(), MoneyCallOptions.none().getCallerName());
  }

  private static TransactionRequest pix() {
    return TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"))
        .referenceId(TransactionFixtures.REFERENCE_ID)
        .build();
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
