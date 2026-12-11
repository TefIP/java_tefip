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
        return headers;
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
    }
    throw new IOException("The terminal sent too many headers");
  }
}
