package br.com.tefip.sdk.testing;

import java.nio.charset.StandardCharsets;

public final class Json {

  private Json() {}

  public static String of(String singleQuoted) {
    return singleQuoted.replace('\'', '"');
  }

  public static byte[] bytes(String singleQuoted) {
    return of(singleQuoted).getBytes(StandardCharsets.UTF_8);
  }
}
