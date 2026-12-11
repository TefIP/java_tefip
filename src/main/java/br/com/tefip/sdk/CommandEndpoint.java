package br.com.tefip.sdk;

import java.time.Duration;

/**
 * A command without a body: {@code POST /ask/cancel}, {@code POST /display/clear} or {@code POST
 * /display/pop}.
 */
public final class CommandEndpoint {

  private final Requester requester;
  private final String path;

  CommandEndpoint(Requester requester, String path) {
    this.requester = requester;
    this.path = path;
  }

  public SuccessResponse post() {
    return post(null);
  }

  public SuccessResponse post(Duration timeout) {
    return requester.json(Call.of("POST", path), timeout, SuccessResponse::read);
  }
}
