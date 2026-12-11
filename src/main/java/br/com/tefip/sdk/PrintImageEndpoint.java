package br.com.tefip.sdk;

import java.time.Duration;

/** Prints an image: {@code POST /print/image}. */
public final class PrintImageEndpoint {

  private final Requester requester;

  PrintImageEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SuccessResponse post(byte[] image) {
    return post(image, null);
  }

  public SuccessResponse post(byte[] image, Duration timeout) {
    Call call =
        Call.of("POST", "/print/image").withBody(Call.nonEmpty(image, "image"), Call.OCTET_STREAM);
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
