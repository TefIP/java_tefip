package br.com.tefip.sdk.testing;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class LocalServer implements AutoCloseable {

  public interface Route {
    void answer(HttpExchange exchange) throws IOException, InterruptedException;
  }

  private final HttpServer server;
  private final ExecutorService executor = Executors.newCachedThreadPool();
  private final Map<String, Route> routes = new ConcurrentHashMap<>();
  private final List<RecordedRequest> requests = Collections.synchronizedList(new ArrayList<>());
  private final CountDownLatch release = new CountDownLatch(1);

  private LocalServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/", this::dispatch);
    server.setExecutor(executor);
    server.start();
  }

  public static LocalServer start() {
    try {
      return new LocalServer();
    } catch (IOException exception) {
      throw new IllegalStateException("could not start the local server", exception);
    }
  }

  public String baseUrl() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  public LocalServer on(String path, Route route) {
    routes.put(path, route);
    return this;
  }

  public List<RecordedRequest> requests() {
    synchronized (requests) {
      return new ArrayList<>(requests);
    }
  }

  public RecordedRequest onlyRequest() {
    List<RecordedRequest> received = requests();
    if (received.size() != 1) {
      throw new AssertionError("expected one request but the server got " + received.size());
    }
    return received.get(0);
  }

  public Route reply(int status, String body) {
    return exchange -> send(exchange, status, body.getBytes(StandardCharsets.UTF_8), false);
  }

  public Route replyChunked(int status, String body) {
    return exchange -> send(exchange, status, body.getBytes(StandardCharsets.UTF_8), true);
  }

  public Route unauthorized() {
    return exchange -> {
      exchange.getResponseHeaders().add("WWW-Authenticate", "Basic realm=\"tefip\"");
      send(exchange, 401, "Unauthorized".getBytes(StandardCharsets.UTF_8), false);
    };
  }

  public Route redirect(String location) {
    return exchange -> {
      exchange.getResponseHeaders().add("Location", location);
      send(exchange, 302, new byte[0], false);
    };
  }

  public Route dropAfterBody() {
    return exchange -> {
      throw new IOException("the test server drops this connection");
    };
  }

  public Route hang() {
    return exchange -> {
      release.await(30, TimeUnit.SECONDS);
      send(exchange, 200, "{}".getBytes(StandardCharsets.UTF_8), false);
    };
  }

  public Route trickle(int bytes, long pauseMillis) {
    return exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStream out = exchange.getResponseBody()) {
        for (int index = 0; index < bytes; index++) {
          out.write(' ');
          out.flush();
          Thread.sleep(pauseMillis);
        }
      }
    };
  }

  public Route stream(String... chunks) {
    return exchange -> {
      exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
      exchange.sendResponseHeaders(200, 0);
      OutputStream out = exchange.getResponseBody();
      for (String chunk : chunks) {
        out.write(chunk.getBytes(StandardCharsets.UTF_8));
        out.flush();
      }
      while (!release.await(100, TimeUnit.MILLISECONDS)) {
        out.write(": heartbeat\n\n".getBytes(StandardCharsets.UTF_8));
        out.flush();
      }
      out.close();
    };
  }

  @Override
  public void close() {
    release.countDown();
    server.stop(0);
    executor.shutdownNow();
  }

  private void dispatch(HttpExchange exchange) throws IOException {
    record(exchange);
    Route route = routes.get(exchange.getRequestURI().getRawPath());
    if (route == null) {
      send(
          exchange,
          404,
          "{\"message\":\"Rota não encontrada\"}".getBytes(StandardCharsets.UTF_8),
          false);
      return;
    }
    try {
      route.answer(exchange);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IOException("the test server stopped", exception);
    }
  }

  private void record(HttpExchange exchange) throws IOException {
    Map<String, String> headers = new LinkedHashMap<>();
    for (Map.Entry<String, List<String>> header : exchange.getRequestHeaders().entrySet()) {
      headers.put(header.getKey().toLowerCase(Locale.ROOT), String.join(",", header.getValue()));
    }
    requests.add(
        new RecordedRequest(
            exchange.getRequestMethod(),
            exchange.getRequestURI().getRawPath()
                + (exchange.getRequestURI().getRawQuery() == null
                    ? ""
                    : "?" + exchange.getRequestURI().getRawQuery()),
            headers,
            readAll(exchange.getRequestBody()),
            exchange.getRemoteAddress().getPort()));
  }

  private static void send(HttpExchange exchange, int status, byte[] body, boolean chunked)
      throws IOException {
    if (!exchange.getResponseHeaders().containsKey("Content-Type")) {
      exchange.getResponseHeaders().add("Content-Type", "application/json");
    }
    exchange.sendResponseHeaders(status, chunked ? 0 : (body.length == 0 ? -1 : body.length));
    try (OutputStream out = exchange.getResponseBody()) {
      out.write(body);
    }
  }

  private static byte[] readAll(InputStream body) throws IOException {
    ByteArrayOutputStream copy = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int count;
    while ((count = body.read(buffer)) > 0) {
      copy.write(buffer, 0, count);
    }
    return copy.toByteArray();
  }
}
