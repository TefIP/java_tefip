package br.com.tefip.sdk;

import java.time.Duration;

/** Shows a carousel of images on the terminal screen: {@code POST /display/carousel}. */
public final class DisplayCarouselEndpoint {

  private final Requester requester;

  DisplayCarouselEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SuccessResponse post(DisplayCarouselRequest request) {
    return post(request, null);
  }

  public SuccessResponse post(DisplayCarouselRequest request, Duration timeout) {
    DisplayCarouselRequest checked = Check.required(request, "request");
    Call call =
        Call.of("POST", "/display/carousel").withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
