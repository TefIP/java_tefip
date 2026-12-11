package br.com.tefip.sdk;

import java.util.Arrays;

/** The answer of {@code GET /info}: the app, its build and whether it can take a payment now. */
public final class TerminalInfo {

  private final String appName;
  private final String version;
  private final String build;
  private final String platform;
  private final String locale;
  private final String timeZone;
  private final String mode;
  private final boolean active;
  private final boolean busy;

  private TerminalInfo(JsonFields json) {
    appName = json.text("appName");
    version = json.text("version");
    build = json.text("build");
    platform = json.text("platform");
    locale = json.text("locale");
    timeZone = json.text("timeZone");
    mode = json.text("mode");
    active = json.flag("isActive");
    busy = json.flag("isBusy");
  }

  static TerminalInfo read(JsonFields json) {
    return new TerminalInfo(json);
  }

  public String getAppName() {
    return appName;
  }

  public String getVersion() {
    return version;
  }

  public String getBuild() {
    return build;
  }

  public String getPlatform() {
    return platform;
  }

  public String getLocale() {
    return locale;
  }

  public String getTimeZone() {
    return timeZone;
  }

  public String getMode() {
    return mode;
  }

  /**
   * Whether the app is in the foreground, as a charge requires.
   *
   * @return {@code true} when the app is in the foreground
   */
  public boolean isActive() {
    return active;
  }

  /**
   * Whether the terminal is running an operation, such as a payment, and refuses another one.
   *
   * @return {@code true} while an operation runs
   */
  public boolean isBusy() {
    return busy;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TerminalInfo
        && Arrays.equals(values(), ((TerminalInfo) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TerminalInfo")
        .add("appName", appName)
        .add("version", version)
        .add("build", build)
        .add("platform", platform)
        .add("locale", locale)
        .add("timeZone", timeZone)
        .add("mode", mode)
        .add("active", active)
        .add("busy", busy)
        .toString();
  }

  private Object[] values() {
    return new Object[] {appName, version, build, platform, locale, timeZone, mode, active, busy};
  }
}
