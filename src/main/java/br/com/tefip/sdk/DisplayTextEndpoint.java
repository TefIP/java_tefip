package br.com.tefip.sdk;

import java.time.Duration;

/** Shows text lines on the terminal screen: {@code POST /display/text}. */
public final class DisplayTextEndpoint {

  private final Requester requester;

  DisplayTextEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SuccessResponse post(DisplayTextRequest request) {
    return post(request, null);
  }

  public SuccessResponse post(DisplayTextRequest request, Duration timeout) {
    DisplayTextRequest checked = Check.required(request, "request");
    Call call = Call.of("POST", "/display/text").withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
