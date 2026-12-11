package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class JsonDetails {

  private final String field;

  private JsonDetails(String field) {
    this.field = field;
  }

  static Map<String, Object> from(Map<?, ?> details, String field) {
    return new JsonDetails(field).copyMap(details);
  }

  private Object copy(Object value) {
    if (value == null || value instanceof String || value instanceof Boolean) {
      return value;
    }
    if (value instanceof Number) {
      return toDecimal((Number) value);
    }
    if (value instanceof Map) {
      return copyMap((Map<?, ?>) value);
    }
    if (value instanceof Collection) {
      return copyList((Collection<?>) value);
    }
    throw refused();
  }

  private Map<String, Object> copyMap(Map<?, ?> map) {
    Map<String, Object> copy = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      if (!(entry.getKey() instanceof String)) {
        throw refused();
      }
      copy.put((String) entry.getKey(), copy(entry.getValue()));
    }
    return Collections.unmodifiableMap(copy);
  }

  private List<Object> copyList(Collection<?> items) {
    List<Object> copy = new ArrayList<>();
    for (Object item : items) {
      copy.add(copy(item));
    }
    return Collections.unmodifiableList(copy);
  }

  private BigDecimal toDecimal(Number number) {
    if (number instanceof BigDecimal) {
      return (BigDecimal) number;
    }
    if (number instanceof BigInteger) {
      return new BigDecimal((BigInteger) number);
    }
    if (number instanceof Double || number instanceof Float) {
      return fromFloatingPoint(number.doubleValue(), number.toString());
    }
    if (number instanceof Long
        || number instanceof Integer
        || number instanceof Short
        || number instanceof Byte) {
      return BigDecimal.valueOf(number.longValue());
    }
    throw refused();
  }

  private BigDecimal fromFloatingPoint(double value, String text) {
    if (Double.isNaN(value) || Double.isInfinite(value)) {
      throw refused();
    }
    return new BigDecimal(text);
  }

  private TefIPValidationException refused() {
    return new TefIPValidationException(
        field + " must hold only text, numbers, booleans, null, lists and maps with text keys");
  }
}
