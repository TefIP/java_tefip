package br.com.tefip.sdk.testing;

import java.io.IOException;
import java.io.InputStream;

public final class TrickleStream extends InputStream {

  private final byte[] bytes;
  private final IOException failureAtEnd;
  private int position;

  public TrickleStream(byte[] bytes, IOException failureAtEnd) {
    this.bytes = bytes.clone();
    this.failureAtEnd = failureAtEnd;
  }

  @Override
  public int read() throws IOException {
    if (position < bytes.length) {
      return bytes[position++] & 0xFF;
    }
    if (failureAtEnd != null) {
      throw failureAtEnd;
    }
    return -1;
  }

  @Override
  public int read(byte[] target, int offset, int length) throws IOException {
    if (length == 0) {
      return 0;
    }
    int next = read();
    if (next < 0) {
      return -1;
    }
    target[offset] = (byte) next;
    return 1;
  }
}
