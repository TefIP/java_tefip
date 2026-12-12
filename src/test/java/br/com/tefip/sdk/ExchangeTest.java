package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ExchangeTest {

  private static final Duration SHORT_LIMIT = Duration.ofMillis(100);
  private static final Duration LIMIT_AFTER_THE_SEND = Duration.ofSeconds(1);

  @Test
  void neverSendsOnceTheCallerStoppedWaitingBeforeTheSend() throws InterruptedException {
    GatedExchange exchange = GatedExchange.holdingBeforeSending();

    assertThrows(IOException.class, () -> exchange.run(SHORT_LIMIT));
    exchange.openTheGate();

    assertTrue(exchange.finishedWithin(5));
    assertFalse(exchange.sent());
  }

  @Test
  void reportsATimeoutBeforeTheSendAsNotSent() {
    GatedExchange exchange = GatedExchange.holdingBeforeSending();

    IOException failure = assertThrows(IOException.class, () -> exchange.run(SHORT_LIMIT));
    exchange.openTheGate();

    assertInstanceOf(RequestNotSentException.class, failure);
    assertInstanceOf(SocketTimeoutException.class, failure.getCause());
  }

  @Test
  void reportsAnInterruptedThreadAsNotSent() {
    GatedExchange exchange = GatedExchange.holdingBeforeSending();
    Thread.currentThread().interrupt();
    try {
      IOException failure = assertThrows(IOException.class, () -> exchange.run(SHORT_LIMIT));

      assertInstanceOf(RequestNotSentException.class, failure);
      assertFalse(exchange.sent());
    } finally {
      Thread.interrupted();
      exchange.openTheGate();
    }
  }

  @Test
  void reportsATimeoutAfterTheSendAsATimeout() {
    GatedExchange exchange = GatedExchange.holdingAfterSending();

    IOException failure = assertThrows(IOException.class, () -> exchange.run(LIMIT_AFTER_THE_SEND));
    exchange.openTheGate();

    assertInstanceOf(SocketTimeoutException.class, failure);
  }
}
