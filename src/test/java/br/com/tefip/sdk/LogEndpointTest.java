package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.LogFixtures;
import br.com.tefip.sdk.testing.TrickleStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LogEndpointTest {

  @Test
  void readsTheLogsWithoutAQueryWhenNothingFilters() {
    FakeTransport transport = FakeTransport.replying(200, LogFixtures.ENTRIES);

    List<LogEntry> entries = client(transport).log().getAll();

    assertEquals(Arrays.asList("GET /logs"), transport.targets());
    LogEntry first = entries.get(0);
    assertEquals(42L, first.getId());
    assertEquals(LogLevel.ERROR, first.getLevel());
    assertEquals(LogSource.HTTP, first.getSource());
    assertEquals("POST /transaction 500", first.getMessage());
    assertEquals(Optional.of("Exception: timeout"), first.getDetails());
    assertEquals(Instant.ofEpochSecond(1704067200), first.getCreatedAt());
    assertEquals(Optional.empty(), entries.get(1).getDetails());
    assertEquals(LogSource.RELAY, entries.get(1).getSource());
  }

  @Test
  void sendsEveryFilterInUtc() {
    FakeTransport transport = FakeTransport.replying(200, "[]");
    LogFilter filter =
        LogFilter.builder()
            .level(LogLevel.WARNING)
            .source(LogSource.APP)
            .dateFrom(OffsetDateTime.of(2026, 1, 1, 9, 0, 0, 0, ZoneOffset.ofHours(-3)).toInstant())
            .dateTo(Instant.parse("2026-01-01T23:59:59.999Z"))
            .limit(100)
            .build();

    client(transport).log().getAll(filter, "falha & ação", false);

    assertEquals(
        Arrays.asList(
            "GET /logs?level=warning&source=app&dateFrom=2026-01-01T12%3A00%3A00.000Z"
                + "&dateTo=2026-01-01T23%3A59%3A59.999Z&limit=100&search=falha%20%26%20a%C3%A7%C3%A3o"
                + "&includeDetails=false"),
        transport.targets());
  }

  @Test
  void refusesALimitBelowOne() {
    assertThrows(TefIPValidationException.class, () -> LogFilter.builder().limit(0));
  }

  @Test
  void downloadsTheZipBytesWithTheFilter() {
    byte[] zip = {0x50, 0x4B, 0x03, 0x04, 0x00};
    FakeTransport transport = new FakeTransport().thenReplyBytes(200, zip);

    byte[] bytes =
        client(transport).log().downloadZip(LogFilter.builder().source(LogSource.HTTP).build());

    assertEquals(Arrays.asList("GET /logs/zip/download?source=http"), transport.targets());
    assertArrayEquals(zip, bytes);
  }

  @Test
  void streamsEntriesReadByteByByteAndSkipsComments() throws IOException {
    String body =
        LogFixtures.padding()
            + "\n"
            + LogFixtures.FIRST_EVENT
            + "\n\n"
            + LogFixtures.HEARTBEAT
            + "\r\n\r\n"
            + LogFixtures.padding()
            + "\n"
            + LogFixtures.SECOND_EVENT
            + "\n\n";
    FakeTransport transport = new FakeTransport().thenReplyStream(200, trickle(body, null));

    List<LogEntry> entries = collect(client(transport).log().stream());

    assertEquals(Arrays.asList("GET /logs/stream"), transport.targets());
    assertTrue(transport.onlyRequest().isStreamingResponse());
    assertEquals(2, entries.size());
    assertEquals(1L, entries.get(0).getId());
    assertEquals("Ação", entries.get(1).getMessage());
    assertEquals(LogLevel.WARNING, entries.get(1).getLevel());
  }

  @Test
  void appliesTheClientTimeoutOnlyToTheStreamHeaders() {
    FakeTransport transport = new FakeTransport().thenReplyStream(200, trickle("", null));
    TefIPClient client =
        TefIPClient.builder().timeout(Duration.ofSeconds(4)).transport(transport).build();

    client.log().stream().close();

    assertEquals(Optional.of(Duration.ofSeconds(4)), transport.onlyRequest().getTimeout());
    assertTrue(transport.onlyRequest().isStreamingResponse());
  }

  @Test
  void endsWithoutEntriesForAnEmptyStream() throws IOException {
    FakeTransport transport = new FakeTransport().thenReplyStream(200, trickle("", null));

    try (LogStream stream = client(transport).log().stream()) {
      assertFalse(stream.hasNext());
      assertThrows(NoSuchElementException.class, stream::next);
    }
  }

  @Test
  void throwsTefIPRequestExceptionWhenTheStreamDrops() {
    IOException reset = new IOException("Connection reset by 10.0.0.9");
    FakeTransport transport =
        new FakeTransport().thenReplyStream(200, trickle(LogFixtures.FIRST_EVENT + "\n", reset));
    LogStream stream = client(transport).log().stream();

    assertEquals(1L, stream.next().getId());
    TefIPRequestException exception = assertThrows(TefIPRequestException.class, stream::hasNext);

    assertEquals(TefIPRequestException.NO_STATUS, exception.getStatusCode());
    assertEquals("The request to the terminal failed with IOException", exception.getMessage());
    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void throwsTefIPUnexpectedResponseExceptionForAnEventItCannotRead() {
    FakeTransport transport =
        new FakeTransport().thenReplyStream(200, trickle(LogFixtures.BROKEN_EVENT + "\n", null));
    LogStream stream = client(transport).log().stream();

    TefIPUnexpectedResponseException exception =
        assertThrows(TefIPUnexpectedResponseException.class, stream::hasNext);

    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void throwsTefIPRequestExceptionWhenTheStreamIsRefused() {
    FakeTransport transport = FakeTransport.replying(401, "Unauthorized");

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client(transport).log().stream());

    assertEquals(401, exception.getStatusCode());
  }

  @Test
  void stopsReadingAfterClose() throws IOException {
    String body = LogFixtures.FIRST_EVENT + "\n\n" + LogFixtures.SECOND_EVENT + "\n\n";
    FakeTransport transport = new FakeTransport().thenReplyStream(200, trickle(body, null));
    LogStream stream = client(transport).log().stream();

    assertEquals(1L, stream.next().getId());
    stream.close();

    assertFalse(stream.hasNext());
  }

  private static TrickleStream trickle(String text, IOException failure) {
    return new TrickleStream(text.getBytes(StandardCharsets.UTF_8), failure);
  }

  private static List<LogEntry> collect(LogStream stream) throws IOException {
    List<LogEntry> entries = new ArrayList<>();
    try (LogStream open = stream) {
      open.forEachRemaining(entries::add);
    }
    return entries;
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
