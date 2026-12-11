package br.com.tefip.sdk;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

/** One entry of the terminal's log. */
public final class LogEntry {

  private final long id;
  private final LogLevel level;
  private final LogSource source;
  private final String message;
  private final String details;
  private final Instant createdAt;

  private LogEntry(JsonFields json) {
    id = json.integer("id");
    level = json.choice("level", LogLevel::fromWire);
    source = json.choice("source", LogSource::fromWire);
    message = json.text("message");
    details = json.optionalText("details");
    createdAt = json.unixTime("createdAt");
  }

  static LogEntry read(JsonFields json) {
    return new LogEntry(json);
  }

  public long getId() {
    return id;
  }

  public LogLevel getLevel() {
    return level;
  }

  public LogSource getSource() {
    return source;
  }

  public String getMessage() {
    return message;
  }

  public Optional<String> getDetails() {
    return Optional.ofNullable(details);
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof LogEntry && Arrays.equals(values(), ((LogEntry) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("LogEntry")
        .add("id", id)
        .add("level", level)
        .add("source", source)
        .add("message", message)
        .add("details", details)
        .add("createdAt", createdAt)
        .toString();
  }

  private Object[] values() {
    return new Object[] {id, level, source, message, details, createdAt};
  }
}
