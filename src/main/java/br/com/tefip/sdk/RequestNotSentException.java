package br.com.tefip.sdk;

import java.io.IOException;

final class RequestNotSentException extends IOException {

  private static final long serialVersionUID = 1L;

  RequestNotSentException(IOException cause) {
    super(cause);
  }
}
