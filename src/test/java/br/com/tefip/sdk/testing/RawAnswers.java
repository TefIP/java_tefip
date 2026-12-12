package br.com.tefip.sdk.testing;

public final class RawAnswers {

  public static final String TRUNCATED_CHARGE =
      "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: 500\r\n\r\n"
          + TransactionFixtures.RESPONSE;
  public static final String INVALID_STATUS_LINE = "HTTP/1.1 OK\r\nContent-Length: 0\r\n\r\n";
  public static final String NOT_HTTP = "hello\r\n\r\n";
  public static final String HUGE_LENGTH =
      "HTTP/1.1 200 OK\r\nContent-Length: 2147483647\r\n\r\n{}";
  public static final String CONFLICTING_LENGTHS =
      "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nContent-Length: 3\r\n\r\n{}";
  public static final String UNKNOWN_TRANSFER_CODING =
      "HTTP/1.1 200 OK\r\nTransfer-Encoding: xchunked\r\n\r\n2\r\n{}\r\n0\r\n\r\n";
  public static final String LENGTH_AND_CHUNKED =
      "HTTP/1.1 200 OK\r\nContent-Length: "
          + TransactionFixtures.RESPONSE.length()
          + "\r\nTransfer-Encoding: chunked\r\n\r\n"
          + chunked(TransactionFixtures.RESPONSE);
  public static final String TWO_TRANSFER_CODINGS =
      "HTTP/1.1 200 OK\r\nTransfer-Encoding: gzip\r\nTransfer-Encoding: chunked\r\n\r\n"
          + chunked(TransactionFixtures.RESPONSE);
  public static final String UNKNOWN_VERSION =
      "HTTP/1.9 200 OK\r\nContent-Length: "
          + TransactionFixtures.RESPONSE.length()
          + "\r\n\r\n"
          + TransactionFixtures.RESPONSE;
  public static final String SIGNED_LENGTH =
      "HTTP/1.1 200 OK\r\nContent-Length: +"
          + TransactionFixtures.RESPONSE.length()
          + "\r\n\r\n"
          + TransactionFixtures.RESPONSE;
  public static final String SIGNED_CHUNK_SIZE =
      "HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n+"
          + chunked(TransactionFixtures.RESPONSE);
  public static final String SIGNED_LAST_CHUNK =
      "HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n"
          + Integer.toHexString(TransactionFixtures.RESPONSE.length())
          + "\r\n"
          + TransactionFixtures.RESPONSE
          + "\r\n-0\r\n\r\n";
  public static final String CONFLICTING_INTERIM_FRAMING =
      "HTTP/1.1 100 Continue\r\nTransfer-Encoding: chunked\r\nContent-Length: 5\r\n\r\n"
          + "HTTP/1.1 409 Conflict\r\nContent-Length: "
          + DeviceFixtures.CONFLICT_ERROR.getBytes(java.nio.charset.StandardCharsets.UTF_8).length
          + "\r\n\r\n"
          + DeviceFixtures.CONFLICT_ERROR;
  public static final String ZERO_PADDED_LENGTH =
      "HTTP/1.1 200 OK\r\nContent-Length: 00000000000000000000000"
          + TransactionFixtures.RESPONSE.length()
          + "\r\n\r\n"
          + TransactionFixtures.RESPONSE;
  public static final String ZERO_PADDED_CHUNK_SIZE =
      "HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n00000000000000000000"
          + chunked(TransactionFixtures.RESPONSE);
  public static final String STATUS_BELOW_100 = "HTTP/1.1 099 Odd\r\nContent-Length: 2\r\n\r\n{}";
  public static final String STATUS_OK = "HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\n{}";

  private RawAnswers() {}

  private static String chunked(String body) {
    return Integer.toHexString(body.length()) + "\r\n" + body + "\r\n0\r\n\r\n";
  }
}
