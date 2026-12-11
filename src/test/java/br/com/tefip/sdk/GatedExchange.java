package br.com.tefip.sdk;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class GatedExchange extends Exchange {

  private final boolean sendsBeforeTheGate;
  private final CountDownLatch gate = new CountDownLatch(1);
  private final CountDownLatch finished = new CountDownLatch(1);
  private volatile boolean sent;

  private GatedExchange(boolean sendsBeforeTheGate) {
    this.sendsBeforeTheGate = sendsBeforeTheGate;
  }

  static GatedExchange holdingBeforeSending() {
    return new GatedExchange(false);
  }

  static GatedExchange holdingAfterSending() {
    return new GatedExchange(true);
  }

  @Override
  TransportResponse exchange() throws IOException {
    try {
      if (sendsBeforeTheGate) {
        send();
      }
      waitForTheGate();
      if (!sendsBeforeTheGate) {
        send();
      }
      return new TransportResponse(200, new ByteArrayInputStream(new byte[0]));
    } finally {
      finished.countDown();
    }
  }

  @Override
  void abort() {}

  void openTheGate() {
    gate.countDown();
  }

  boolean finishedWithin(long seconds) throws InterruptedException {
    return finished.await(seconds, TimeUnit.SECONDS);
  }

  boolean sent() {
    return sent;
  }

  private void send() throws IOException {
    startSending();
    sent = true;
  }

  private void waitForTheGate() throws InterruptedIOException {
    try {
      gate.await();
    } catch (InterruptedException exception) {
      throw new InterruptedIOException("the gate was interrupted");
    }
  }
}
