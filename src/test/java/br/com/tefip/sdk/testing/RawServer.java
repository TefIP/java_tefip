package br.com.tefip.sdk.testing;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

public final class RawServer implements AutoCloseable {

  private final ServerSocket listener;
  private final byte[] answer;
  private final AtomicInteger requests = new AtomicInteger();

  private RawServer(String answer) throws IOException {
    this.listener = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    this.answer = answer.getBytes(StandardCharsets.UTF_8);
    Thread acceptor = new Thread(this::acceptAll, "raw-server");
    acceptor.setDaemon(true);
    acceptor.start();
  }

  public static RawServer answering(String answer) {
    try {
      return new RawServer(answer);
    } catch (IOException exception) {
      throw new IllegalStateException("could not start the raw server", exception);
    }
  }

  public String baseUrl() {
    return "http://127.0.0.1:" + listener.getLocalPort();
  }

  public int requests() {
    return requests.get();
  }

  @Override
  public void close() {
    try {
      listener.close();
    } catch (IOException exception) {
      throw new IllegalStateException("could not stop the raw server", exception);
    }
  }

  private void acceptAll() {
    while (!listener.isClosed()) {
      try (Socket client = listener.accept()) {
        readRequest(client.getInputStream());
        requests.incrementAndGet();
        OutputStream out = client.getOutputStream();
        out.write(answer);
        out.flush();
      } catch (IOException exception) {
        return;
      }
    }
  }

  private static void readRequest(InputStream in) throws IOException {
    ByteArrayOutputStream head = new ByteArrayOutputStream();
    while (!head.toString("ISO-8859-1").endsWith("\r\n\r\n")) {
      int next = in.read();
      if (next < 0) {
        return;
      }
      head.write(next);
    }
    for (int left = lengthOf(head.toString("ISO-8859-1")); left > 0; left--) {
      if (in.read() < 0) {
        return;
      }
    }
  }

  private static int lengthOf(String head) {
    for (String line : head.split("\r\n")) {
      if (line.toLowerCase(Locale.ROOT).startsWith("content-length:")) {
        return Integer.parseInt(line.substring(line.indexOf(':') + 1).trim());
      }
    }
    return 0;
  }
}
