package br.com.tefip.sdk;

import java.util.Optional;

final class ModelText {

  private final StringBuilder text;
  private boolean first = true;

  private ModelText(String type) {
    text = new StringBuilder(type).append('{');
  }

  static ModelText of(String type) {
    return new ModelText(type);
  }

  ModelText add(String name, Object value) {
    Object shown = value instanceof Optional ? ((Optional<?>) value).orElse(null) : value;
    if (shown == null) {
      return this;
    }
    if (!first) {
      text.append(", ");
    }
    first = false;
    text.append(name).append('=').append(shown);
    return this;
  }

  @Override
  public String toString() {
    return text + "}";
  }
}
