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
  public static final String STATUS_OK = "HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\n{}";

  private RawAnswers() {}
}
