package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JsonWriterTest {

  @ParameterizedTest
  @CsvSource({
    "10.5, {\"amount\":10.5}",
    "10.50, {\"amount\":10.50}",
    "300, {\"amount\":300}",
    "0.01, {\"amount\":0.01}",
    "1E+2, {\"amount\":100}",
    "123456789.12, {\"amount\":123456789.12}"
  })
  void writesTheExactDecimalWithoutScientificNotation(String amount, String expected) {
    BigDecimal value = new BigDecimal(amount);

    assertEquals(expected, JsonWriter.objectText(json -> json.number("amount", value)));
  }

  @Test
  void writesTheSameNumbersUnderACommaDecimalLocale() {
    Locale previous = Locale.getDefault();
    Locale.setDefault(new Locale("pt", "BR"));
    try {
      BigDecimal sum = new BigDecimal("0.1").add(new BigDecimal("0.2"));
      assertEquals("{\"amount\":0.3}", JsonWriter.objectText(json -> json.number("amount", sum)));
    } finally {
      Locale.setDefault(previous);
    }
  }

  @Test
  void keepsUnicodeAndSlashesReadable() {
    assertEquals(
        "{\"text\":\"Balcão/1 <a>\"}",
        JsonWriter.objectText(json -> json.string("text", "Balcão/1 <a>")));
  }

  @Test
  void escapesQuotesBackslashesAndControlCharacters() {
    assertEquals(
        "{\"text\":\"a\\\"b\\\\c\\nd\\te\\u0001\"}",
        JsonWriter.objectText(json -> json.string("text", "a\"b\\c\nd\te\u0001")));
  }

  @Test
  void leavesOutOptionalPropertiesWithoutValue() {
    String text =
        JsonWriter.objectText(
            json ->
                json.optionalString("a", null)
                    .optionalNumber("b", null)
                    .optionalInteger("c", null)
                    .optionalLong("d", null)
                    .optionalFlag("e", null)
                    .optionalTree("f", null)
                    .integer("g", 1));

    assertEquals("{\"g\":1}", text);
  }

  @Test
  void writesNestedObjectsAndArraysWithCommas() {
    String text =
        JsonWriter.objectText(
            json ->
                json.flag("ok", true)
                    .object("inner", inner -> inner.optionalInteger("n", 2).optionalLong("m", 3L))
                    .array("list", Arrays.asList("x", "y"), (item, value) -> item.value(value))
                    .array("empty", Collections.<String>emptyList(), JsonWriter::value));

    assertEquals(
        "{\"ok\":true,\"inner\":{\"n\":2,\"m\":3},\"list\":[\"x\",\"y\"],\"empty\":[]}", text);
  }

  @Test
  void writesAJsonTreeAsGiven() {
    Map<String, Object> tree = new LinkedHashMap<>();
    tree.put("table", new BigDecimal("12"));
    tree.put("note", null);
    tree.put("tags", Arrays.asList("a", Boolean.FALSE));

    assertEquals(
        "{\"details\":{\"table\":12,\"note\":null,\"tags\":[\"a\",false]}}",
        JsonWriter.objectText(json -> json.optionalTree("details", tree)));
  }

  @Test
  void writesATopLevelArrayAsUtf8Bytes() {
    byte[] bytes =
        JsonWriter.valueBytes(
            json -> json.array(Arrays.asList("ção"), (item, value) -> item.value(value)));

    assertEquals("[\"ção\"]", new String(bytes, StandardCharsets.UTF_8));
  }
}
