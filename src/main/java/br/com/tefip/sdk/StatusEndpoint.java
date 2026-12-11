package br.com.tefip.sdk;

import java.time.Duration;

/** Whether the server answers: {@code GET /status}. */
public final class StatusEndpoint {

  private final Requester requester;

  StatusEndpoint(Requester requester) {
    this.requester = requester;
  }

  public TerminalStatus get() {
    return get(null);
  }

  public TerminalStatus get(Duration timeout) {
    return requester.json(Call.of("GET", "/status"), timeout, TerminalStatus::read);
  }
}
