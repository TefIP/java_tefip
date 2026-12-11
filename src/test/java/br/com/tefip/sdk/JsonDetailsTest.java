package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonDetailsTest {

  @Test
  void copiesTextNumbersBooleansNullMapsAndLists() {
    Map<String, Object> details = new LinkedHashMap<>();
    details.put("text", "x");
    details.put("int", 12);
    details.put("long", 3L);
    details.put("big", new BigInteger("12345678901234567890"));
    details.put("decimal", new BigDecimal("1.50"));
    details.put("double", 0.5d);
    details.put("flag", true);
    details.put("none", null);
    details.put("list", Arrays.asList(1, "a"));
    details.put("map", Collections.singletonMap("k", "v"));

    String json =
        JsonWriter.objectText(
            writer -> writer.optionalTree("details", JsonDetails.from(details, "details")));

    assertEquals(
        "{\"details\":{\"text\":\"x\",\"int\":12,\"long\":3,\"big\":12345678901234567890,"
            + "\"decimal\":1.50,\"double\":0.5,\"flag\":true,\"none\":null,\"list\":[1,\"a\"],"
            + "\"map\":{\"k\":\"v\"}}}",
        json);
  }

  @Test
  void keepsTheDetailsGivenWhenTheCallerChangesItsMapLater() {
    Map<String, Object> details = new HashMap<>();
    details.put("a", 1);

    Map<String, Object> copy = JsonDetails.from(details, "details");
    details.put("b", 2);

    assertEquals(Collections.singletonMap("a", BigDecimal.ONE), copy);
  }

  @Test
  void refusesValuesThatAreNotJson() {
    assertThrows(
        TefIPValidationException.class,
        () -> JsonDetails.from(Collections.singletonMap("v", Double.NaN), "details"));
    assertThrows(
        TefIPValidationException.class,
        () -> JsonDetails.from(Collections.singletonMap("v", Double.POSITIVE_INFINITY), "details"));
    assertThrows(
        TefIPValidationException.class,
        () -> JsonDetails.from(Collections.singletonMap("v", new Object()), "details"));
  }

  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void refusesANestedMapWithAKeyThatIsNotText() {
    Map nested = new HashMap();
    nested.put(1, "x");

    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class,
            () -> JsonDetails.from(Collections.singletonMap("v", nested), "details"));

    assertEquals(
        "details must hold only text, numbers, booleans, null, lists and maps with text keys",
        exception.getMessage());
  }
}
