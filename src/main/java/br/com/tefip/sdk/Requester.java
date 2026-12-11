package br.com.tefip.sdk;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

final class Requester {

  private static final int BUFFER_SIZE = 8192;
  private static final int FIRST_SUCCESS = 200;
  private static final int FIRST_NON_SUCCESS = 300;

  private final String baseUrl;
  private final Map<String, String> headers;
  private final Duration timeout;
  private final TefIPTransport transport;

  Requester(
      String baseUrl, Map<String, String> headers, Duration timeout, TefIPTransport transport) {
    this.baseUrl = baseUrl;
    this.headers = headers;
    this.timeout = timeout;
    this.transport = transport;
  }

  String baseUrl() {
    return baseUrl;
  }

  <T> T json(Call call, Duration callTimeout, Function<JsonFields, T> read) {
    return parsed(call, callTimeout, root -> read.apply(JsonFields.of(root, "response")));
  }

  <T> T parsed(Call call, Duration callTimeout, Function<Object, T> read) {
    byte[] body = bytes(call, callTimeout);
    try {
      return read.apply(JsonParser.parse(body));
    } catch (JsonSyntaxException | ResponseShapeException exception) {
      throw new TefIPUnexpectedResponseException(exception.getMessage(), call.movesMoney());
    }
  }

  byte[] bytes(Call call, Duration callTimeout) {
    Duration limit = limitOf(call, callTimeout);
    TransportResponse response = open(call, limit, false);
    try {
      return readAll(response.getBody());
    } catch (IOException | RuntimeException exception) {
      throw failure(exception, call, limit);
    } finally {
      closeQuietly(response);
    }
  }

  TransportResponse stream(Call call, Duration callTimeout) {
    return open(call, limitOf(call, callTimeout), true);
  }

  static TefIPRequestException failure(Exception exception, Call call, Duration limit) {
    if (exception instanceof RequestNotSentException) {
      return failure((Exception) exception.getCause(), limit, false);
    }
    return failure(exception, limit, call.movesMoney());
  }

  private static TefIPRequestException failure(
      Exception exception, Duration limit, boolean outcomeUnknown) {
    if (exception instanceof SocketTimeoutException) {
      String seconds = limit == null ? "" : " after " + TimeLimit.describe(limit) + " seconds";
      return TefIPRequestException.withoutStatus("The request timed out" + seconds, outcomeUnknown);
    }
    if (exception instanceof InterruptedIOException) {
      Thread.currentThread().interrupt();
      return TefIPRequestException.withoutStatus("The request was interrupted", outcomeUnknown);
    }
    return TefIPRequestException.withoutStatus(
        "The request to the terminal failed with " + nameOf(exception), outcomeUnknown);
  }

  private TransportResponse open(Call call, Duration limit, boolean streaming) {
    if (Thread.currentThread().isInterrupted()) {
      throw TefIPRequestException.withoutStatus(
          "The request was not sent because the thread is interrupted", false);
    }
    TransportResponse response = send(call, limit, streaming);
    int status = response.getStatusCode();
    if (status >= FIRST_SUCCESS && status < FIRST_NON_SUCCESS) {
      return response;
    }
    byte[] body = readErrorBody(response);
    throw StatusError.from(status, body, call.movesMoney());
  }

  private TransportResponse send(Call call, Duration limit, boolean streaming) {
    TransportResponse response;
    try {
      response = transport.send(toRequest(call, limit, streaming));
    } catch (IOException | RuntimeException exception) {
      throw failure(exception, call, limit);
    }
    if (response == null) {
      throw TefIPRequestException.withoutStatus(
          "The transport returned no response", call.movesMoney());
    }
    return response;
  }

  private Duration limitOf(Call call, Duration callTimeout) {
    if (callTimeout != null) {
      return TimeLimit.check(callTimeout, "timeout");
    }
    return call.kind() == Call.Kind.QUERY ? timeout : null;
  }

  private TransportRequest toRequest(Call call, Duration limit, boolean streaming) {
    Map<String, String> requestHeaders = new LinkedHashMap<>(headers);
    requestHeaders.putAll(call.headers());
    return new TransportRequest(
        call.method(),
        baseUrl + call.target(),
        Collections.unmodifiableMap(requestHeaders),
        call.body(),
        call.contentType(),
        limit,
        streaming,
        call.movesMoney());
  }

  private static byte[] readErrorBody(TransportResponse response) {
    try {
      return readAll(response.getBody());
    } catch (IOException | RuntimeException exception) {
      return new byte[0];
    } finally {
      closeQuietly(response);
    }
  }

  static byte[] readAll(InputStream body) throws IOException {
    ByteArrayOutputStream copy = new ByteArrayOutputStream();
    byte[] buffer = new byte[BUFFER_SIZE];
    int count;
    while ((count = body.read(buffer)) > 0) {
      copy.write(buffer, 0, count);
    }
    return copy.toByteArray();
  }

  static void closeQuietly(TransportResponse response) {
    try {
      response.close();
    } catch (IOException | RuntimeException exception) {
      return;
    }
  }

  private static String nameOf(Exception exception) {
    String simpleName = exception.getClass().getSimpleName();
    return simpleName.isEmpty() ? exception.getClass().getName() : simpleName;
  }
}
