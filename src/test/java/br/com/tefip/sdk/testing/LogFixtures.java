package br.com.tefip.sdk.testing;

import br.com.tefip.sdk.LogFilter;
import br.com.tefip.sdk.LogLevel;
import br.com.tefip.sdk.LogSource;
import java.time.Instant;

public final class LogFixtures {

  public static final String ENTRIES =
      Json.of(
          "[{'id':42,'level':'error','source':'http','message':'POST /transaction 500',"
              + "'details':'Exception: timeout','createdAt':1704067200},"
              + "{'id':43,'level':'info','source':'relay','message':'ok','createdAt':1704067205}]");
  public static final String FIRST_EVENT =
      Json.of(
          "data: {'id':1,'level':'info','source':'http','message':'POST /transaction 200','details':null,"
              + "'createdAt':1704067200}");
  public static final String SECOND_EVENT =
      Json.of(
          "data:{'id':2,'level':'warning','source':'app','message':'Ação','createdAt':1704067205}");
  public static final String BROKEN_EVENT = "data: {\"id\":";
  public static final String HEARTBEAT = ": heartbeat";

  private LogFixtures() {}

  public static String padding() {
    StringBuilder text = new StringBuilder(":");
    for (int index = 0; index < 1500; index++) {
      text.append(' ');
    }
    return text.toString();
  }

  public static LogFilter filter() {
    return LogFilter.builder()
        .level(LogLevel.ERROR)
        .source(LogSource.HTTP)
        .dateFrom(Instant.parse("2026-01-01T00:00:00Z"))
        .dateTo(Instant.parse("2026-01-02T00:00:00Z"))
        .limit(50)
        .build();
  }
}
