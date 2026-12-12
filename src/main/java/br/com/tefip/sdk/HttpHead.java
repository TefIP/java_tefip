package br.com.tefip.sdk;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class HttpHead {

  private static final int MOST_HEADERS = 200;

  private HttpHead() {}

  static Map<String, String> read(InputStream in) throws IOException {
    Map<String, String> headers = new LinkedHashMap<>();
    for (int count = 0; count <= MOST_HEADERS; count++) {
      String line = SocketExchange.readLine(in);
      if (line.isEmpty()) {
        return framed(headers);
      }
      int colon = line.indexOf(':');
      if (colon <= 0) {
        throw new IOException("The terminal sent an invalid header");
      }
      String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
      String value = line.substring(colon + 1).trim();
      String earlier = headers.put(name, value);
      if (earlier != null && name.equals("content-length") && !earlier.equals(value)) {
        throw new IOException("The terminal sent two different Content-Length headers");
      }
      if (earlier != null && name.equals("transfer-encoding")) {
        throw new IOException("The terminal sent more than one Transfer-Encoding header");
      }
    }
    throw new IOException("The terminal sent too many headers");
  }

  private static Map<String, String> framed(Map<String, String> headers) throws IOException {
    if (headers.containsKey("transfer-encoding") && headers.containsKey("content-length")) {
      throw new IOException("The terminal sent both Transfer-Encoding and Content-Length");
    }
    return headers;
  }
}
