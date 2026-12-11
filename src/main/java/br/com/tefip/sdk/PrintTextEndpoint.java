package br.com.tefip.sdk;

import java.time.Duration;
import java.util.List;

/** Prints text lines: {@code POST /print/text}. */
public final class PrintTextEndpoint {

  private final Requester requester;

  PrintTextEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SuccessResponse post(List<TextLine> lines) {
    return post(lines, null);
  }

  public SuccessResponse post(List<TextLine> lines, Duration timeout) {
    byte[] body = JsonWriter.valueBytes(json -> TextLine.writeAll(json, lines));
    Call call = Call.of("POST", "/print/text").withJson(body);
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
