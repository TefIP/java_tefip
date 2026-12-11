package br.com.tefip.sdk;

import java.util.function.Function;

final class Wire {

  private Wire() {}

  static <E> E find(E[] values, String wire, Function<E, String> wireOf) {
    for (E value : values) {
      if (wireOf.apply(value).equals(wire)) {
        return value;
      }
    }
    return null;
  }
}
