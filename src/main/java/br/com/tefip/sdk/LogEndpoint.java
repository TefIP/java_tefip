package br.com.tefip.sdk;

import java.time.Duration;
import java.util.List;

/** The terminal's log: {@code GET /logs}, {@code /logs/zip/download} and {@code /logs/stream}. */
public final class LogEndpoint {

  private final Requester requester;

  LogEndpoint(Requester requester) {
    this.requester = requester;
  }

  public List<LogEntry> getAll() {
    return getAll(LogFilter.none(), null, null, null);
  }

  public List<LogEntry> getAll(LogFilter filter) {
    return getAll(filter, null, null, null);
  }

  public List<LogEntry> getAll(LogFilter filter, String search, Boolean includeDetails) {
    return getAll(filter, search, includeDetails, null);
  }

  /**
   * Reads log entries.
   *
   * @param filter which entries to read
   * @param search text the entries must contain; none when {@code null}
   * @param includeDetails whether to include the details; the terminal's default when {@code null}
   * @param timeout the time limit; the client timeout when {@code null}
   * @return the entries
   */
  public List<LogEntry> getAll(
      LogFilter filter, String search, Boolean includeDetails, Duration timeout) {
    Call call =
        Check.required(filter, "filter")
            .applyTo(Call.of("GET", "/logs"))
            .withQuery("search", search)
            .withQuery("includeDetails", includeDetails == null ? null : includeDetails.toString());
    return requester.parsed(
        call, timeout, root -> JsonFields.listOf(root, LogEntry::read, "response"));
  }

  public byte[] downloadZip(LogFilter filter) {
    return downloadZip(filter, null);
  }

  /**
   * Downloads the entries as a ZIP file holding {@code tefip_logs.log}.
   *
   * @param filter which entries to include
   * @param timeout the time limit; the client timeout when {@code null}
   * @return the ZIP bytes
   */
  public byte[] downloadZip(LogFilter filter, Duration timeout) {
    Call call = Check.required(filter, "filter").applyTo(Call.of("GET", "/logs/zip/download"));
    return requester.bytes(call, timeout);
  }

  public LogStream stream() {
    return stream(null);
  }

  /**
   * Opens the live log. The time limit covers only the wait for the response headers; the stream
   * then stays open until closed.
   *
   * @param timeout the limit for the headers; the client timeout when {@code null}
   * @return the open stream
   */
  public LogStream stream(Duration timeout) {
    Call call = Call.of("GET", "/logs/stream");
    return new LogStream(requester.stream(call, timeout), call);
  }
}
