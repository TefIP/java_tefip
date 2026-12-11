package br.com.tefip.sdk.testing;

import java.io.IOException;
import java.io.InputStream;

public final class FailingStream extends InputStream {

  private final IOException failure;

  public FailingStream(IOException failure) {
    this.failure = failure;
  }

  @Override
  public int read() throws IOException {
    throw failure;
  }
}
