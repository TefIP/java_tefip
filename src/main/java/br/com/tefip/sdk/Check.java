package br.com.tefip.sdk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Check {

  private Check() {}

  static <T> T required(T value, String field) {
    if (value == null) {
      throw new TefIPValidationException(field + " is required");
    }
    return value;
  }

  static String text(String value, String field) {
    if (value == null) {
      throw new TefIPValidationException(field + " is required");
    }
    return value;
  }

  static int atLeastOne(int value, String field) {
    if (value < 1) {
      throw new TefIPValidationException(field + " must be 1 or more");
    }
    return value;
  }

  static <T> List<T> nonEmptyCopy(List<T> items, String field) {
    if (items == null || items.isEmpty() || items.contains(null)) {
      throw new TefIPValidationException(field + " must have at least one item and no null item");
    }
    return Collections.unmodifiableList(new ArrayList<>(items));
  }
}
