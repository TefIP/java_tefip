package br.com.tefip.sdk;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpRetryException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

final class UrlConnectionExchange extends Exchange {

  private static final int FIRST_ERROR = 400;
  private static final int FIRST_STATUS = 100;

  private final TransportRequest request;
  private volatile HttpURLConnection connection;

  UrlConnectionExchange(TransportRequest request) {
    this.request = request;
  }

  @Override
  TransportResponse exchange() throws IOException {
    HttpURLConnection opened = open();
    connection = opened;
    try {
      return exchangeOver(opened);
    } catch (IOException | RuntimeException exception) {
      opened.disconnect();
      throw exception;
    }
  }

  private TransportResponse exchangeOver(HttpURLConnection opened) throws IOException {
    opened.connect();
    startSending();
    sendBody(opened);
    int status = statusOf(opened);
    InputStream body = bodyOf(opened, status);
    if (request.isStreamingResponse()) {
      return new TransportResponse(status, new DisconnectingStream(body, opened));
    }
    try {
      return new TransportResponse(status, new ByteArrayInputStream(Requester.readAll(body)));
    } finally {
      opened.disconnect();
    }
  }

  @Override
  void abort() {
    HttpURLConnection opened = connection;
    if (opened != null) {
      opened.disconnect();
    }
  }

  private HttpURLConnection open() throws IOException {
    HttpURLConnection opened = (HttpURLConnection) new URL(request.getUrl()).openConnection();
    opened.setInstanceFollowRedirects(false);
    opened.setUseCaches(false);
    opened.setRequestMethod(request.getMethod());
    int limit = millisOf(request.getTimeout().orElse(null));
    opened.setConnectTimeout(limit);
    opened.setReadTimeout(request.isStreamingResponse() ? 0 : limit);
    opened.setRequestProperty("Connection", "close");
    for (Map.Entry<String, String> header : request.getHeaders().entrySet()) {
      opened.setRequestProperty(header.getKey(), header.getValue());
    }
    request.getContentType().ifPresent(type -> opened.setRequestProperty("Content-Type", type));
    if (sendsBody()) {
      opened.setDoOutput(true);
      opened.setFixedLengthStreamingMode(request.getBody().orElse(new byte[0]).length);
    }
    return opened;
  }

  private void sendBody(HttpURLConnection opened) throws IOException {
    if (!sendsBody()) {
      return;
    }
    byte[] body = request.getBody().orElse(new byte[0]);
    try (OutputStream out = opened.getOutputStream()) {
      out.write(body);
    }
  }

  private boolean sendsBody() {
    String method = request.getMethod();
    if (method.equals("GET") || method.equals("HEAD")) {
      return false;
    }
    return !method.equals("DELETE") || request.getBody().isPresent();
  }

  private static int statusOf(HttpURLConnection opened) throws IOException {
    int status;
    try {
      status = opened.getResponseCode();
    } catch (HttpRetryException exception) {
      status = exception.responseCode();
    }
    if (status < FIRST_STATUS) {
      throw new IOException("The terminal sent an invalid status line");
    }
    return status;
  }

  private static InputStream bodyOf(HttpURLConnection opened, int status) throws IOException {
    if (status < FIRST_ERROR) {
      return opened.getInputStream();
    }
    InputStream error = opened.getErrorStream();
    return error == null ? new ByteArrayInputStream(new byte[0]) : error;
  }

  private static final class DisconnectingStream extends FilterInputStream {

    private final HttpURLConnection opened;

    DisconnectingStream(InputStream body, HttpURLConnection opened) {
      super(body);
      this.opened = opened;
    }

    @Override
    public void close() {
      opened.disconnect();
    }
  }
}
