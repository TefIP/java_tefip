package br.com.tefip.sdk;

final class JsonSyntaxException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  JsonSyntaxException(String message) {
    super(message);
  }
}
