package br.com.tefip.sdk;

/** The request was refused before sending. The message names the field and the expected shape. */
public final class TefIPValidationException extends TefIPException {

  private static final long serialVersionUID = 1L;

  TefIPValidationException(String message) {
    super(message, false);
  }
}
