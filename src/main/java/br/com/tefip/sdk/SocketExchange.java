package br.com.tefip.sdk;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

final class SocketExchange extends Exchange {

  private static final int HTTP_PORT = 80;
  private static final int HTTPS_PORT = 443;
  private static final int LONGEST_LINE = 16 * 1024;
  private static final int FIRST_FINAL_STATUS = 200;
  private static final int CONTINUE_LIMIT = 10;
  private static final int LARGEST_BODY = 4 * 1024 * 1024;
  private static final String ANDROID_POLICY = "android.security.NetworkSecurityPolicy";

  private final TransportRequest request;
  private volatile Socket socket;

  SocketExchange(TransportRequest request) {
    this.request = request;
  }

  @Override
  TransportResponse exchange() throws IOException {
    URI target = targetOf(request.getUrl());
    try {
      Socket connected = connect(target);
      startSending();
      write(connected.getOutputStream(), target);
      return read(new BufferedInputStream(connected.getInputStream()));
    } finally {
      abort();
    }
  }

  @Override
  void abort() {
    Socket opened = socket;
    if (opened == null) {
      return;
    }
    try {
      opened.close();
    } catch (IOException exception) {
      return;
    }
  }

  private static URI targetOf(String url) throws IOException {
    try {
      return new URI(url);
    } catch (URISyntaxException exception) {
      throw new IOException("The request URL is not valid");
    }
  }

  private Socket connect(URI target) throws IOException {
    boolean secure = target.getScheme().equalsIgnoreCase("https");
    int port = target.getPort() >= 0 ? target.getPort() : (secure ? HTTPS_PORT : HTTP_PORT);
    int limit = millisOf(request.getTimeout().orElse(null));
    if (!secure && !cleartextPermitted(target.getHost())) {
      throw new IOException("Android does not permit cleartext traffic to " + target.getHost());
    }
    Socket plain = new Socket();
    socket = plain;
    plain.connect(new InetSocketAddress(target.getHost(), port), limit);
    plain.setSoTimeout(limit);
    if (!secure) {
      return plain;
    }
    return secured(plain, target.getHost(), port);
  }

  private static boolean cleartextPermitted(String uriHost) {
    String host =
        uriHost.startsWith("[") && uriHost.endsWith("]")
            ? uriHost.substring(1, uriHost.length() - 1)
            : uriHost;
    Class<?> policy;
    try {
      policy = Class.forName(ANDROID_POLICY);
    } catch (ClassNotFoundException exception) {
      return true;
    }
    try {
      Object instance = policy.getMethod("getInstance").invoke(null);
      Object permitted =
          policy.getMethod("isCleartextTrafficPermitted", String.class).invoke(instance, host);
      return Boolean.TRUE.equals(permitted);
    } catch (ReflectiveOperationException | RuntimeException exception) {
      return false;
    }
  }

  private Socket secured(Socket plain, String host, int port) throws IOException {
    SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
    SSLSocket secure = (SSLSocket) factory.createSocket(plain, host, port, true);
    socket = secure;
    SSLParameters parameters = secure.getSSLParameters();
    parameters.setEndpointIdentificationAlgorithm("HTTPS");
    secure.setSSLParameters(parameters);
    secure.startHandshake();
    return secure;
  }

  private void write(OutputStream out, URI target) throws IOException {
    byte[] body = request.getBody().orElse(new byte[0]);
    String path =
        target.getRawPath() == null || target.getRawPath().isEmpty() ? "/" : target.getRawPath();
    String query = target.getRawQuery() == null ? "" : "?" + target.getRawQuery();
    StringBuilder head = new StringBuilder();
    head.append(request.getMethod()).append(' ').append(path).append(query).append(" HTTP/1.1\r\n");
    head.append("Host: ").append(target.getRawAuthority()).append("\r\n");
    head.append("Connection: close\r\n");
    head.append("Content-Length: ").append(body.length).append("\r\n");
    request
        .getContentType()
        .ifPresent(type -> head.append("Content-Type: ").append(type).append("\r\n"));
    for (Map.Entry<String, String> header : request.getHeaders().entrySet()) {
      head.append(header.getKey()).append(": ").append(header.getValue()).append("\r\n");
    }
    head.append("\r\n");
    out.write(head.toString().getBytes(StandardCharsets.ISO_8859_1));
    out.write(body);
    out.flush();
  }

  private static TransportResponse read(InputStream in) throws IOException {
    for (int round = 0; round < CONTINUE_LIMIT; round++) {
      int status = statusOf(readLine(in));
      Map<String, String> headers = HttpHead.read(in);
      if (status >= FIRST_FINAL_STATUS) {
        return new TransportResponse(status, bodyOf(in, headers));
      }
    }
    throw new IOException("The terminal sent too many interim responses");
  }

  private static int statusOf(String line) throws IOException {
    String[] parts = line.split(" ", 3);
    boolean valid =
        parts.length >= 2
            && (parts[0].equals("HTTP/1.1") || parts[0].equals("HTTP/1.0"))
            && parts[1].matches("[1-5][0-9][0-9]");
    if (!valid) {
      throw new IOException("The terminal sent an invalid status line");
    }
    return Integer.parseInt(parts[1]);
  }

  private static InputStream bodyOf(InputStream in, Map<String, String> headers)
      throws IOException {
    String encoding = headers.get("transfer-encoding");
    String length = headers.get("content-length");
    if (encoding != null) {
      return new ByteArrayInputStream(readLimited(chunkedBodyOf(in, encoding)));
    }
    if (length != null) {
      return new ByteArrayInputStream(readExactly(in, lengthOf(length)));
    }
    return new ByteArrayInputStream(readLimited(in));
  }

  private static InputStream chunkedBodyOf(InputStream in, String encoding) throws IOException {
    if (!encoding.trim().toLowerCase(Locale.ROOT).equals("chunked")) {
      throw new IOException("The terminal sent a transfer coding the SDK does not read");
    }
    return new ChunkedBodyStream(in);
  }

  private static long lengthOf(String value) throws IOException {
    long length;
    if (!value.trim().matches("[0-9]+")) {
      throw new IOException("The terminal sent an invalid Content-Length");
    }
    try {
      length = Long.parseLong(value.trim());
    } catch (NumberFormatException exception) {
      throw new IOException("The terminal sent an invalid Content-Length");
    }
    if (length < 0) {
      throw new IOException("The terminal sent an invalid Content-Length");
    }
    if (length > LARGEST_BODY) {
      throw tooLarge();
    }
    return length;
  }

  private static byte[] readLimited(InputStream body) throws IOException {
    ByteArrayOutputStream copy = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int count;
    while ((count = body.read(buffer)) > 0) {
      if (copy.size() + count > LARGEST_BODY) {
        throw tooLarge();
      }
      copy.write(buffer, 0, count);
    }
    return copy.toByteArray();
  }

  private static IOException tooLarge() {
    return new IOException("The terminal sent a body larger than " + LARGEST_BODY + " bytes");
  }

  private static byte[] readExactly(InputStream in, long length) throws IOException {
    byte[] bytes = new byte[(int) length];
    int read = 0;
    while (read < bytes.length) {
      int count = in.read(bytes, read, bytes.length - read);
      if (count < 0) {
        throw new IOException("The terminal closed the connection before the end of the body");
      }
      read += count;
    }
    return bytes;
  }

  static String readLine(InputStream in) throws IOException {
    ByteArrayOutputStream line = new ByteArrayOutputStream();
    int next;
    while ((next = in.read()) != '\n') {
      if (next < 0) {
        throw new IOException("The terminal closed the connection before the end of the head");
      }
      if (line.size() >= LONGEST_LINE) {
        throw new IOException("The terminal sent a line that is too long");
      }
      line.write(next);
    }
    String text = new String(line.toByteArray(), StandardCharsets.ISO_8859_1);
    return text.endsWith("\r") ? text.substring(0, text.length() - 1) : text;
  }
}
