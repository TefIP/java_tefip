package br.com.tefip.sdk;

import java.time.Duration;

/** The app and its state: {@code GET /info}. */
public final class InfoEndpoint {

  private final Requester requester;

  InfoEndpoint(Requester requester) {
    this.requester = requester;
  }

  public TerminalInfo get() {
    return get(null);
  }

  public TerminalInfo get(Duration timeout) {
    return requester.json(Call.of("GET", "/info"), timeout, TerminalInfo::read);
  }
}
