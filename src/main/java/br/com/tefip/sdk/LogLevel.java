package br.com.tefip.sdk;

/** The severity of a log entry. */
public enum LogLevel {
  FATAL("fatal"),
  ERROR("error"),
  WARNING("warning"),
  INFO("info"),
  TRACE("trace"),
  PATH("path"),
  DEBUG("debug");

  private final String wire;

  LogLevel(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static LogLevel fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
