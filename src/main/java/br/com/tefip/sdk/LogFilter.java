package br.com.tefip.sdk;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Which log entries to read. Criteria left out do not filter. */
public final class LogFilter {

  private static final LogFilter NONE = new Builder().build();
  private static final DateTimeFormatter UTC_MILLIS =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT)
          .withZone(ZoneOffset.UTC);

  private final LogLevel level;
  private final LogSource source;
  private final Instant dateFrom;
  private final Instant dateTo;
  private final Integer limit;

  private LogFilter(Builder builder) {
    level = builder.level;
    source = builder.source;
    dateFrom = builder.dateFrom;
    dateTo = builder.dateTo;
    limit = builder.limit;
  }

  public static Builder builder() {
    return new Builder();
  }

  static LogFilter none() {
    return NONE;
  }

  public Optional<LogLevel> getLevel() {
    return Optional.ofNullable(level);
  }

  public Optional<LogSource> getSource() {
    return Optional.ofNullable(source);
  }

  public Optional<Instant> getDateFrom() {
    return Optional.ofNullable(dateFrom);
  }

  public Optional<Instant> getDateTo() {
    return Optional.ofNullable(dateTo);
  }

  public Optional<Integer> getLimit() {
    return Optional.ofNullable(limit);
  }

  Call applyTo(Call call) {
    return call.withQuery("level", level == null ? null : level.wire())
        .withQuery("source", source == null ? null : source.wire())
        .withQuery("dateFrom", dateFrom == null ? null : UTC_MILLIS.format(dateFrom))
        .withQuery("dateTo", dateTo == null ? null : UTC_MILLIS.format(dateTo))
        .withQuery("limit", limit == null ? null : limit.toString());
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof LogFilter && Arrays.equals(values(), ((LogFilter) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("LogFilter")
        .add("level", level)
        .add("source", source)
        .add("dateFrom", dateFrom)
        .add("dateTo", dateTo)
        .add("limit", limit)
        .toString();
  }

  private Object[] values() {
    return new Object[] {level, source, dateFrom, dateTo, limit};
  }

  /** Builds a {@link LogFilter}. */
  public static final class Builder {

    private LogLevel level;
    private LogSource source;
    private Instant dateFrom;
    private Instant dateTo;
    private Integer limit;

    private Builder() {}

    public Builder level(LogLevel value) {
      level = value;
      return this;
    }

    public Builder source(LogSource value) {
      source = value;
      return this;
    }

    /**
     * The first moment to include, sent in UTC with milliseconds.
     *
     * @param moment the start
     * @return this builder
     */
    public Builder dateFrom(Instant moment) {
      dateFrom = moment;
      return this;
    }

    /**
     * The last moment to include, sent in UTC with milliseconds.
     *
     * @param moment the end
     * @return this builder
     */
    public Builder dateTo(Instant moment) {
      dateTo = moment;
      return this;
    }

    /**
     * The most entries to return.
     *
     * @param count 1 or more
     * @return this builder
     */
    public Builder limit(int count) {
      limit = Check.atLeastOne(count, "limit");
      return this;
    }

    public LogFilter build() {
      return new LogFilter(this);
    }
  }
}
