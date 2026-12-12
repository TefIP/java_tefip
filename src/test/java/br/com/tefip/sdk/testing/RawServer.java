package br.com.tefip.sdk.testing;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class RawServer implements AutoCloseable {

  private static final int CLIENT_CLOSE_WAIT_MILLIS = 5000;

  private final ServerSocket listener;
  private final byte[] answer;
  private final boolean waitsForTheClientToClose;
  private final AtomicInteger requests = new AtomicInteger();
  private final CountDownLatch clientClosed = new CountDownLatch(1);

  private RawServer(String answer, boolean waitsForTheClientToClose, InetAddress address)
      throws IOException {
    this.listener = new ServerSocket(0, 50, address);
    this.answer = answer.getBytes(StandardCharsets.UTF_8);
    this.waitsForTheClientToClose = waitsForTheClientToClose;
    Thread acceptor = new Thread(this::acceptAll, "raw-server");
    acceptor.setDaemon(true);
    acceptor.start();
  }

  public static RawServer answering(String answer) {
    return start(answer, false, InetAddress.getLoopbackAddress());
  }

  public static RawServer answeringOnIpv6Loopback(String answer) {
    try {
      return start(answer, false, InetAddress.getByName("::1"));
    } catch (UnknownHostException exception) {
      throw new IllegalStateException("no IPv6 loopback address", exception);
    }
  }

  public static RawServer answeringAndKeepingTheConnection(String answer) {
    return start(answer, true, InetAddress.getLoopbackAddress());
  }

  private static RawServer start(
      String answer, boolean waitsForTheClientToClose, InetAddress address) {
    try {
      return new RawServer(answer, waitsForTheClientToClose, address);
    } catch (IOException exception) {
      throw new IllegalStateException("could not start the raw server", exception);
    }
  }

  public String baseUrl() {
    String host = listener.getInetAddress() instanceof Inet6Address ? "[::1]" : "127.0.0.1";
    return "http://" + host + ":" + listener.getLocalPort();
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
        if (waitsForTheClientToClose) {
          waitForTheClientToClose(client);
        }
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

  public boolean clientClosedWithin(long seconds) throws InterruptedException {
    return clientClosed.await(seconds, TimeUnit.SECONDS);
  }

  private void waitForTheClientToClose(Socket client) throws IOException {
    client.setSoTimeout(CLIENT_CLOSE_WAIT_MILLIS);
    try {
      while (client.getInputStream().read() >= 0) {
        continue;
      }
      clientClosed.countDown();
    } catch (SocketTimeoutException exception) {
      return;
    } catch (IOException exception) {
      clientClosed.countDown();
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
