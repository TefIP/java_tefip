package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

final class JsonFields {

  private static final int LONGEST_INTEGER_DIGITS = 19;

  private final Map<?, ?> members;
  private final String prefix;

  private JsonFields(Map<?, ?> members, String prefix) {
    this.members = members;
    this.prefix = prefix;
  }

  static JsonFields of(Object value, String path) {
    if (!(value instanceof Map)) {
      throw new ResponseShapeException(path + " must be a JSON object");
    }
    return new JsonFields((Map<?, ?>) value, "");
  }

  static <T> List<T> listOf(Object value, Function<JsonFields, T> read, String path) {
    if (!(value instanceof List)) {
      throw new ResponseShapeException(path + " must be a JSON array");
    }
    return readItems((List<?>) value, read, path + "[]");
  }

  String text(String name) {
    return (String) required(name, String.class, "a string");
  }

  String nullableText(String name) {
    return (String) nullable(name, String.class, "a string");
  }

  String optionalText(String name) {
    return (String) optional(name, String.class, "a string");
  }

  BigDecimal number(String name) {
    return (BigDecimal) required(name, BigDecimal.class, "a number");
  }

  BigDecimal optionalNumber(String name) {
    return (BigDecimal) optional(name, BigDecimal.class, "a number");
  }

  long integer(String name) {
    return toLong(name, number(name));
  }

  Long optionalInteger(String name) {
    BigDecimal value = optionalNumber(name);
    return value == null ? null : toLong(name, value);
  }

  int int32(String name) {
    long value = integer(name);
    if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
      throw shape(name, "a 32-bit integer");
    }
    return (int) value;
  }

  boolean flag(String name) {
    return (Boolean) required(name, Boolean.class, "a boolean");
  }

  Boolean optionalFlag(String name) {
    return (Boolean) optional(name, Boolean.class, "a boolean");
  }

  Instant unixTime(String name) {
    return toInstant(name, integer(name));
  }

  Instant optionalUnixTime(String name) {
    Long seconds = optionalInteger(name);
    return seconds == null ? null : toInstant(name, seconds);
  }

  <E> E choice(String name, Function<String, E> fromWire) {
    return toChoice(name, text(name), fromWire);
  }

  <E> E optionalChoice(String name, Function<String, E> fromWire) {
    String wire = optionalText(name);
    return wire == null ? null : toChoice(name, wire, fromWire);
  }

  JsonFields object(String name) {
    return new JsonFields((Map<?, ?>) required(name, Map.class, "a JSON object"), path(name) + ".");
  }

  JsonFields optionalObject(String name) {
    Map<?, ?> value = (Map<?, ?>) optional(name, Map.class, "a JSON object");
    return value == null ? null : new JsonFields(value, path(name) + ".");
  }

  Map<String, Object> nullableObject(String name) {
    return asTree((Map<?, ?>) nullable(name, Map.class, "a JSON object"));
  }

  Map<String, Object> optionalDetails(String name) {
    Object value = members.get(name);
    if (value == null || value instanceof Map) {
      return asTree((Map<?, ?>) value);
    }
    if (value instanceof String) {
      return detailsFromText(name, (String) value);
    }
    throw shape(name, "a JSON object or the JSON text of an object");
  }

  <T> List<T> list(String name, Function<JsonFields, T> read) {
    return readItems((List<?>) required(name, List.class, "a JSON array"), read, path(name) + "[]");
  }

  <T> List<T> optionalList(String name, Function<JsonFields, T> read) {
    List<?> items = (List<?>) optional(name, List.class, "a JSON array");
    return items == null ? Collections.<T>emptyList() : readItems(items, read, path(name) + "[]");
  }

  <T> List<T> optionalAbsentList(String name, Function<JsonFields, T> read) {
    List<?> items = (List<?>) optional(name, List.class, "a JSON array");
    return items == null ? null : readItems(items, read, path(name) + "[]");
  }

  List<String> texts(String name) {
    List<?> items = (List<?>) required(name, List.class, "a JSON array");
    List<String> texts = new ArrayList<>();
    for (Object item : items) {
      if (!(item instanceof String)) {
        throw shape(name, "a list of strings");
      }
      texts.add((String) item);
    }
    return Collections.unmodifiableList(texts);
  }

  private static <T> List<T> readItems(List<?> items, Function<JsonFields, T> read, String path) {
    List<T> values = new ArrayList<>();
    for (Object item : items) {
      if (!(item instanceof Map)) {
        throw new ResponseShapeException(path + " must hold JSON objects");
      }
      values.add(read.apply(new JsonFields((Map<?, ?>) item, path + ".")));
    }
    return Collections.unmodifiableList(values);
  }

  private Map<String, Object> detailsFromText(String name, String text) {
    if (text.equals("null")) {
      return null;
    }
    try {
      Object parsed = JsonParser.parse(text);
      if (parsed instanceof Map) {
        return asTree((Map<?, ?>) parsed);
      }
    } catch (JsonSyntaxException exception) {
      throw shape(name, "a JSON object or the JSON text of an object");
    }
    throw shape(name, "a JSON object or the JSON text of an object");
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asTree(Map<?, ?> object) {
    return (Map<String, Object>) object;
  }

  private Object required(String name, Class<?> type, String shape) {
    Object value = nullable(name, type, shape);
    if (value == null) {
      throw shape(name, shape);
    }
    return value;
  }

  private Object nullable(String name, Class<?> type, String shape) {
    if (!members.containsKey(name)) {
      throw new ResponseShapeException(path(name) + " is missing");
    }
    return optional(name, type, shape);
  }

  private Object optional(String name, Class<?> type, String shape) {
    Object value = members.get(name);
    if (value != null && !type.isInstance(value)) {
      throw shape(name, shape);
    }
    return value;
  }

  private long toLong(String name, BigDecimal value) {
    if ((long) value.precision() - value.scale() > LONGEST_INTEGER_DIGITS) {
      throw shape(name, "an integer");
    }
    if (value.signum() == 0) {
      return 0;
    }
    BigDecimal stripped = value.stripTrailingZeros();
    if (stripped.scale() > 0) {
      throw shape(name, "an integer");
    }
    try {
      BigInteger exact = stripped.toBigIntegerExact();
      if (exact.bitLength() < Long.SIZE) {
        return exact.longValue();
      }
    } catch (ArithmeticException exception) {
      throw shape(name, "an integer");
    }
    throw shape(name, "an integer");
  }

  private Instant toInstant(String name, long seconds) {
    try {
      return Instant.ofEpochSecond(seconds);
    } catch (DateTimeException exception) {
      throw shape(name, "a Unix time in seconds");
    }
  }

  private <E> E toChoice(String name, String wire, Function<String, E> fromWire) {
    E value = fromWire.apply(wire);
    if (value == null) {
      throw new ResponseShapeException(path(name) + " has a value the SDK does not know");
    }
    return value;
  }

  private ResponseShapeException shape(String name, String shape) {
    return new ResponseShapeException(path(name) + " must be " + shape);
  }

  private String path(String name) {
    return prefix + name;
  }
}
