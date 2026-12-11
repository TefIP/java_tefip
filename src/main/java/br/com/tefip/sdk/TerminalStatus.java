package br.com.tefip.sdk;

import java.util.Arrays;

/** The answer of {@code GET /status} and {@code POST /restart}. */
public final class TerminalStatus {

  private final String status;
  private final long uptimeSeconds;
  private final String startedAt;

  private TerminalStatus(String status, long uptimeSeconds, String startedAt) {
    this.status = status;
    this.uptimeSeconds = uptimeSeconds;
    this.startedAt = startedAt;
  }

  static TerminalStatus read(JsonFields json) {
    return new TerminalStatus(
        json.text("status"), json.integer("uptimeSeconds"), json.text("startedAt"));
  }

  public String getStatus() {
    return status;
  }

  public long getUptimeSeconds() {
    return uptimeSeconds;
  }

  /**
   * When the server started, as the terminal wrote it (ISO 8601).
   *
   * @return the start time text
   */
  public String getStartedAt() {
    return startedAt;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TerminalStatus
        && Arrays.equals(values(), ((TerminalStatus) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TerminalStatus")
        .add("status", status)
        .add("uptimeSeconds", uptimeSeconds)
        .add("startedAt", startedAt)
        .toString();
  }

  private Object[] values() {
    return new Object[] {status, uptimeSeconds, startedAt};
  }
}
