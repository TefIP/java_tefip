package br.com.tefip.sdk;

import java.io.IOException;
import java.io.InputStream;

final class ChunkedBodyStream extends InputStream {

  private final InputStream in;
  private long left;
  private boolean ended;

  ChunkedBodyStream(InputStream in) {
    this.in = in;
  }

  @Override
  public int read() throws IOException {
    byte[] one = new byte[1];
    int count = read(one, 0, 1);
    return count < 0 ? -1 : one[0] & 0xFF;
  }

  @Override
  public int read(byte[] target, int offset, int length) throws IOException {
    if (length == 0) {
      return 0;
    }
    if (!nextChunk()) {
      return -1;
    }
    int count = in.read(target, offset, (int) Math.min(length, left));
    if (count < 0) {
      throw new IOException("The terminal closed the connection before the end of the body");
    }
    left -= count;
    if (left == 0 && !SocketExchange.readLine(in).isEmpty()) {
      throw new IOException("The terminal sent an invalid chunk");
    }
    return count;
  }

  @Override
  public void close() throws IOException {
    in.close();
  }

  private boolean nextChunk() throws IOException {
    if (ended) {
      return false;
    }
    if (left > 0) {
      return true;
    }
    left = sizeOf(SocketExchange.readLine(in));
    if (left == 0) {
      HttpHead.read(in);
      ended = true;
      return false;
    }
    return true;
  }

  private static long sizeOf(String line) throws IOException {
    int extension = line.indexOf(';');
    String hex = (extension >= 0 ? line.substring(0, extension) : line).trim();
    if (!hex.matches("[0-9A-Fa-f]+")) {
      throw new IOException("The terminal sent an invalid chunk size");
    }
    try {
      long size = Long.parseLong(hex, 16);
      if (size >= 0 && size <= Integer.MAX_VALUE) {
        return size;
      }
    } catch (NumberFormatException exception) {
      throw new IOException("The terminal sent an invalid chunk size");
    }
    throw new IOException("The terminal sent an invalid chunk size");
  }
}
