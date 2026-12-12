package br.com.tefip.sdk;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

abstract class Exchange {

  private static final String WORKER_NAME = "tefip-sdk-exchange";
  private static final String ABORT_NAME = "tefip-sdk-abort";

  private enum Stage {
    PREPARING,
    CANCELLED,
    SENDING
  }

  private final Object stageLock = new Object();
  private Stage stage = Stage.PREPARING;

  abstract TransportResponse exchange() throws IOException;

  abstract void abort();

  final void startSending() throws IOException {
    synchronized (stageLock) {
      if (stage == Stage.CANCELLED) {
        throw new RequestNotSentException(
            new InterruptedIOException("The exchange was cancelled before sending"));
      }
      stage = Stage.SENDING;
    }
  }

  private boolean cancelBeforeSending() {
    synchronized (stageLock) {
      if (stage == Stage.PREPARING) {
        stage = Stage.CANCELLED;
      }
      return stage == Stage.CANCELLED;
    }
  }

  private TransportResponse exchangeOnce() throws IOException {
    try {
      return exchange();
    } catch (RequestNotSentException exception) {
      throw exception;
    } catch (IOException exception) {
      synchronized (stageLock) {
        if (stage != Stage.SENDING) {
          throw new RequestNotSentException(exception);
        }
      }
      throw exception;
    }
  }

  static int millisOf(Duration limit) {
    return limit == null ? 0 : (int) Math.max(1, limit.toMillis());
  }

  final TransportResponse run(Duration limit) throws IOException {
    if (Thread.currentThread().isInterrupted()) {
      throw new RequestNotSentException(
          new InterruptedIOException("The thread was interrupted before sending"));
    }
    FutureTask<TransportResponse> task = new FutureTask<>(this::exchangeOnce);
    Thread worker = new Thread(task, WORKER_NAME);
    worker.setDaemon(true);
    worker.start();
    return await(task, limit);
  }

  private TransportResponse await(FutureTask<TransportResponse> task, Duration limit)
      throws IOException {
    try {
      return limit == null ? task.get() : task.get(limit.toNanos(), TimeUnit.NANOSECONDS);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw stopped(new InterruptedIOException("The exchange was interrupted"));
    } catch (TimeoutException exception) {
      throw stopped(new SocketTimeoutException("The exchange timed out"));
    } catch (ExecutionException exception) {
      throw rethrown(exception.getCause());
    }
  }

  private IOException stopped(IOException reason) {
    boolean notSent = cancelBeforeSending();
    abortInBackground();
    return notSent ? new RequestNotSentException(reason) : reason;
  }

  private void abortInBackground() {
    Thread aborter = new Thread(this::abort, ABORT_NAME);
    aborter.setDaemon(true);
    aborter.start();
  }

  private static IOException rethrown(Throwable cause) {
    if (cause instanceof IOException) {
      return (IOException) cause;
    }
    if (cause instanceof RuntimeException) {
      throw (RuntimeException) cause;
    }
    if (cause instanceof Error) {
      throw (Error) cause;
    }
    return new IOException("The exchange failed with " + cause.getClass().getName());
  }
}
