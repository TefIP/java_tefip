package br.com.tefip.sdk;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * The live log of the terminal ({@code GET /logs/stream}), one entry per event. {@link #hasNext()}
 * blocks until the next entry arrives or the stream ends. Close it when done. {@link #close()} may
 * be called from another thread: it returns at once, and a waiting {@link #hasNext()} returns
 * {@code false} when the next line arrives from the terminal, which sends a heartbeat every 30
 * seconds.
 */
public final class LogStream implements Iterator<LogEntry>, Closeable {

  private static final String DATA_FIELD = "data:";
  private static final String CLOSER_NAME = "tefip-sdk-close";

  private final TransportResponse response;
  private final BufferedReader reader;
  private final Call call;
  private volatile boolean closed;
  private LogEntry next;

  LogStream(TransportResponse response, Call call) {
    this.response = response;
    this.call = call;
    this.reader =
        new BufferedReader(new InputStreamReader(response.getBody(), StandardCharsets.UTF_8));
  }

  @Override
  public boolean hasNext() {
    if (next != null) {
      return true;
    }
    if (closed) {
      return false;
    }
    next = readEntry();
    return next != null;
  }

  @Override
  public LogEntry next() {
    if (!hasNext()) {
      throw new NoSuchElementException("The log stream has no more entries");
    }
    LogEntry entry = next;
    next = null;
    return entry;
  }

  /** Ends the stream and its connection without waiting for a read in progress. */
  @Override
  public void close() {
    if (closed) {
      return;
    }
    closed = true;
    Thread closer = new Thread(() -> Requester.closeQuietly(response), CLOSER_NAME);
    closer.setDaemon(true);
    closer.start();
  }

  private LogEntry readEntry() {
    try {
      String line;
      while (!closed && (line = reader.readLine()) != null) {
        if (line.startsWith(DATA_FIELD)) {
          return parse(line.substring(DATA_FIELD.length()));
        }
      }
      close();
      return null;
    } catch (IOException | RuntimeException exception) {
      return failed(exception);
    }
  }

  private LogEntry failed(Exception exception) {
    if (closed) {
      return null;
    }
    close();
    if (exception instanceof TefIPException) {
      throw (TefIPException) exception;
    }
    throw Requester.failure(exception, call, null);
  }

  private LogEntry parse(String data) {
    try {
      return LogEntry.read(JsonFields.of(JsonParser.parse(data.trim()), "event"));
    } catch (JsonSyntaxException | ResponseShapeException exception) {
      throw new TefIPUnexpectedResponseException(exception.getMessage(), false);
    }
  }
}
