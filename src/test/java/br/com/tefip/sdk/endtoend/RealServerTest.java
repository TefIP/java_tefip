package br.com.tefip.sdk.endtoend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.Card;
import br.com.tefip.sdk.CardStatus;
import br.com.tefip.sdk.CardType;
import br.com.tefip.sdk.LogEntry;
import br.com.tefip.sdk.LogFilter;
import br.com.tefip.sdk.LogSource;
import br.com.tefip.sdk.LogStream;
import br.com.tefip.sdk.MoneyCallOptions;
import br.com.tefip.sdk.PaymentMethod;
import br.com.tefip.sdk.SaleClosingOptions;
import br.com.tefip.sdk.SaleCoupon;
import br.com.tefip.sdk.SaleItem;
import br.com.tefip.sdk.SalePaymentType;
import br.com.tefip.sdk.SuccessResponse;
import br.com.tefip.sdk.TefIPClient;
import br.com.tefip.sdk.TefIPRequestException;
import br.com.tefip.sdk.TransactionOrigin;
import br.com.tefip.sdk.TransactionRecord;
import br.com.tefip.sdk.TransactionResponse;
import br.com.tefip.sdk.TransactionStatus;
import br.com.tefip.sdk.testing.endtoend.RealTerminal;
import br.com.tefip.sdk.testing.endtoend.RealTerminalFixtures;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = RealTerminal.URL_VARIABLE, matches = ".+")
class RealServerTest {

  private static final Duration STREAM_DEADLINE = Duration.ofSeconds(60);
  private static final int REQUESTS_TO_FILL_THE_STREAM = 8;
  private static final int EVENTS_TO_LOOK_AT = 50;

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void readsTheStatusAndTheInfo() {
    TefIPClient tefip = RealTerminal.client();

    assertTrue(tefip.status().get().getUptimeSeconds() >= 0);
    assertFalse(tefip.info().get().isBusy());
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void chargesOnceReadsTheRowBackAndReversesIt() {
    TefIPClient tefip = RealTerminal.client();
    Instant before = Instant.now().minusSeconds(5);

    TransactionResponse approval =
        tefip
            .transaction()
            .post(RealTerminalFixtures.charge(), RealTerminalFixtures.chargeOptions());
    TransactionRecord stored = tefip.transaction().get(RealTerminalFixtures.CHARGE_REFERENCE_ID);

    assertTrue(approval.getNsu().isPresent());
    assertEquals(Optional.of(RealTerminalFixtures.CHARGE_REFERENCE_ID), stored.getReferenceId());
    assertEquals(0, RealTerminalFixtures.CHARGE_AMOUNT.compareTo(stored.getAmount()));
    assertEquals(PaymentMethod.CREDIT, stored.getType());
    assertEquals(TransactionStatus.PAID, stored.getTransactionStatus());
    assertEquals(Optional.of(TransactionOrigin.API), stored.getChargeOrigin());
    assertEquals(Optional.of(RealTerminalFixtures.CALLER_NAME), stored.getChargeIdentification());
    Instant createdAt = stored.getCreatedAt().get();
    assertTrue(
        createdAt.isAfter(before) && createdAt.isBefore(Instant.now().plusSeconds(5)),
        createdAt.toString());
    assertTrue(
        tefip.transaction().getAll().stream()
            .anyMatch(
                row ->
                    row.getReferenceId()
                        .equals(Optional.of(RealTerminalFixtures.CHARGE_REFERENCE_ID))));

    TefIPRequestException repeated =
        assertThrows(
            TefIPRequestException.class,
            () ->
                tefip
                    .transaction()
                    .post(RealTerminalFixtures.charge(), RealTerminalFixtures.chargeOptions()));
    assertEquals(403, repeated.getStatusCode());
    assertFalse(repeated.isOutcomeUnknown());

    tefip
        .reversal()
        .post(RealTerminalFixtures.CHARGE_REFERENCE_ID, RealTerminalFixtures.reversalOptions());
    TransactionRecord reversed = tefip.transaction().get(RealTerminalFixtures.CHARGE_REFERENCE_ID);
    assertEquals(TransactionStatus.CANCELLED, reversed.getTransactionStatus());
    assertEquals(
        Optional.of(RealTerminalFixtures.REVERSAL_CALLER_NAME),
        reversed.getReversalIdentification());
    assertTrue(reversed.getCancelledAt().isPresent());
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void keepsAReferenceIdWithSpaceAndSlashOnTheOrderQueue() {
    TefIPClient tefip = RealTerminal.client();

    Card created = tefip.card().post(RealTerminalFixtures.paymentCard());
    Card again = tefip.card().post(RealTerminalFixtures.paymentCard());
    Card read = tefip.card().get(RealTerminalFixtures.CARD_REFERENCE_ID);
    Card cancelled = tefip.card().delete(RealTerminalFixtures.CARD_REFERENCE_ID);

    assertEquals(RealTerminalFixtures.CARD_REFERENCE_ID, created.getReferenceId());
    assertEquals(created.getId(), again.getId());
    assertEquals(created.getId(), read.getId());
    assertEquals(CardType.PAYMENT, read.getType());
    assertEquals(0, new BigDecimal("150.90").compareTo(read.getAmount().get()));
    assertEquals(CardStatus.PENDING, read.getStatus());
    assertEquals(CardStatus.CANCELLED, cancelled.getStatus());
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void completesAnOrderResolvedOutsideTheTerminal() {
    TefIPClient tefip = RealTerminal.client();

    tefip.card().post(RealTerminalFixtures.printCard());
    Card completed = tefip.card().complete(RealTerminalFixtures.PRINT_CARD_REFERENCE_ID);

    assertEquals(CardStatus.COMPLETED, completed.getStatus());
    assertEquals(Optional.of(true), completed.getResult().get().getResolvedExternally());
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void runsASaleFromOpeningToFinalizing() {
    TefIPClient tefip = RealTerminal.client();

    SaleCoupon opened = tefip.sale().post(RealTerminalFixtures.sale());
    SaleItem item = tefip.saleItem().post(RealTerminalFixtures.item());
    tefip.saleDiscount().post(RealTerminalFixtures.discount());
    tefip.salePayment().post(RealTerminalFixtures.payment());
    SaleCoupon coupon = tefip.sale().get();
    TefIPRequestException conflict =
        assertThrows(TefIPRequestException.class, () -> tefip.sale().post());
    SuccessResponse finalized =
        tefip.saleFinalize().post(SaleClosingOptions.builder().showResultScreen(false).build());
    TefIPRequestException closed =
        assertThrows(TefIPRequestException.class, () -> tefip.sale().get());

    assertEquals(Optional.of("João da Silva"), opened.getSale().getCustomerName());
    assertEquals(0, new BigDecimal("10.50").compareTo(item.getTotal()));
    assertEquals("ITEM-001", coupon.getItems().get(0).getId());
    assertEquals(SalePaymentType.PIX, coupon.getPayments().get(0).getType());
    assertEquals(0, new BigDecimal("10.50").compareTo(coupon.getSummary().getSubtotal()));
    assertEquals(0, new BigDecimal("9.50").compareTo(coupon.getSummary().getTotal()));
    assertEquals(409, conflict.getStatusCode());
    assertFalse(finalized.getMessage().isEmpty());
    assertEquals(404, closed.getStatusCode());
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void readsTheLogsTheTerminalRecorded() {
    TefIPClient tefip = RealTerminal.client();
    tefip.status().get();

    List<LogEntry> logs =
        tefip
            .log()
            .getAll(LogFilter.builder().source(LogSource.HTTP).limit(5).build(), null, false);

    assertFalse(logs.isEmpty());
    assertEquals(LogSource.HTTP, logs.get(0).getSource());
    if (!RealTerminal.throughRelay()) {
      byte[] zip = tefip.log().downloadZip(LogFilter.builder().limit(5).build());
      assertEquals("PK", new String(zip, 0, 2, StandardCharsets.US_ASCII));
    }
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  @DisabledIfEnvironmentVariable(named = RealTerminal.RELAY_VARIABLE, matches = "1")
  void streamsTheLogsAsTheyArrive() {
    TefIPClient tefip = RealTerminal.client();
    LogStream stream = tefip.log().stream();
    Thread deadline = RealTerminal.closeAfter(stream, STREAM_DEADLINE);
    for (int request = 0; request < REQUESTS_TO_FILL_THE_STREAM; request++) {
      tefip.status().get();
    }

    try {
      assertTrue(nextHttpEntryOf(stream).getId() > 0);
    } finally {
      stream.close();
      deadline.interrupt();
    }
  }

  @Test
  @DisabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void keepsTheStatusOfAPlainTextUnauthorizedAnswer() {
    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class, () -> RealTerminal.anonymousClient().status().get());

    assertEquals(401, exception.getStatusCode());
    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  @EnabledIfEnvironmentVariable(named = RealTerminal.BUSY_VARIABLE, matches = "1")
  void treatsTheBusyAnswerOfTheTerminalAsKnown() {
    TefIPClient tefip = RealTerminal.client();

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () ->
                tefip
                    .transaction()
                    .post(
                        RealTerminalFixtures.busyCharge(),
                        MoneyCallOptions.timeout(RealTerminal.TIMEOUT)));

    assertEquals(503, exception.getStatusCode());
    assertFalse(exception.isOutcomeUnknown());
    assertTrue(exception.isTerminalBusy());
    assertTrue(tefip.info().get().isBusy());
  }

  private static LogEntry nextHttpEntryOf(LogStream stream) {
    for (int read = 0; read < EVENTS_TO_LOOK_AT; read++) {
      assertTrue(stream.hasNext(), "The stream ended without an HTTP event");
      LogEntry entry = stream.next();
      if (entry.getSource() == LogSource.HTTP) {
        return entry;
      }
    }
    throw new AssertionError("No HTTP event among the first " + EVENTS_TO_LOOK_AT);
  }
}
