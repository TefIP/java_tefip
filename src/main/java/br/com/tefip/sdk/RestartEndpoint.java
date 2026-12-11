package br.com.tefip.sdk;

import java.time.Duration;

/** Restarts the app: {@code POST /restart}. */
public final class RestartEndpoint {

  private final Requester requester;

  RestartEndpoint(Requester requester) {
    this.requester = requester;
  }

  public TerminalStatus post() {
    return post(null);
  }

  public TerminalStatus post(Duration timeout) {
    return requester.json(Call.of("POST", "/restart"), timeout, TerminalStatus::read);
  }
}
