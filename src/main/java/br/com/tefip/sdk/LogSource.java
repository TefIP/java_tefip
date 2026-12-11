package br.com.tefip.sdk;

/** Where a log entry came from. */
public enum LogSource {
  APP("app"),
  ROUTER("router"),
  HTTP("http"),
  RELAY("relay");

  private final String wire;

  LogSource(String wire) {
    this.wire = wire;
  }

  String wire() {
    return wire;
  }

  static LogSource fromWire(String wire) {
    return Wire.find(values(), wire, value -> value.wire);
  }
}
