package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JsonParserTest {

  @Test
  void readsEveryKindOfValueInOrder() {
    Map<?, ?> object =
        (Map<?, ?>)
            JsonParser.parse(
                "{ \"s\":\"a\", \"n\":10.50, \"i\":-3, \"e\":1.5e2, \"t\":true, \"f\":false,"
                    + " \"z\":null, \"l\":[1,\"x\"], \"o\":{} }");

    assertEquals(
        Arrays.asList("s", "n", "i", "e", "t", "f", "z", "l", "o"),
        Arrays.asList(object.keySet().toArray()));
    assertEquals("a", object.get("s"));
    assertEquals(new BigDecimal("10.50"), object.get("n"));
    assertEquals(new BigDecimal("-3"), object.get("i"));
    assertEquals(0, new BigDecimal("150").compareTo((BigDecimal) object.get("e")));
    assertEquals(Boolean.TRUE, object.get("t"));
    assertEquals(Boolean.FALSE, object.get("f"));
    assertTrue(object.containsKey("z"));
    assertNull(object.get("z"));
    assertEquals(Arrays.asList(new BigDecimal("1"), "x"), object.get("l"));
    assertTrue(((Map<?, ?>) object.get("o")).isEmpty());
  }

  @Test
  void decodesEscapesAndSurrogatePairs() {
    Object text = JsonParser.parse("\"a\\\"b\\\\c\\/d\\n\\u00e7\\ud83d\\ude00\"");

    assertEquals("a\"b\\c/d\nç\uD83D\uDE00", text);
  }

  @Test
  void readsUtf8Bytes() {
    byte[] bytes = "{\"message\":\"Ação\"}".getBytes(StandardCharsets.UTF_8);

    assertEquals("Ação", ((Map<?, ?>) JsonParser.parse(bytes)).get("message"));
  }

  @Test
  void returnsCollectionsTheCallerCannotChange() {
    List<?> list = (List<?>) JsonParser.parse("[1]");

    assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "   ",
        "{",
        "[1,]",
        "{\"a\":1,}",
        "01",
        "+1",
        ".5",
        "1.",
        "1e",
        "-",
        "\"abc",
        "\"a\u0001b\"",
        "\"\\x\"",
        "\"\\u12\"",
        "{'a':1}",
        "NaN",
        "tru",
        "nul",
        "{} {}",
        "[1] x",
        "{\"a\" 1}",
        "{1:2}"
      })
  void refusesTextThatIsNotJson(String text) {
    assertThrows(JsonSyntaxException.class, () -> JsonParser.parse(text));
  }

  @Test
  void refusesBytesThatAreNotUtf8() {
    byte[] latin1 = {'"', (byte) 0xE7, '"'};

    assertThrows(JsonSyntaxException.class, () -> JsonParser.parse(latin1));
  }

  @Test
  void refusesNestingDeeperThanTheLimit() {
    StringBuilder deep = new StringBuilder();
    for (int level = 0; level < 600; level++) {
      deep.append('[');
    }

    assertThrows(JsonSyntaxException.class, () -> JsonParser.parse(deep.toString()));
  }

  @Test
  void refusesANumberWithAnExponentBeyondTheLimit() {
    assertThrows(JsonSyntaxException.class, () -> JsonParser.parse("{\"n\":1e10000}"));
    assertThrows(JsonSyntaxException.class, () -> JsonParser.parse("{\"n\":1e-10000}"));
  }

  @Test
  void readsANumberWithAnExponentAtTheLimit() {
    assertEquals(
        new BigDecimal("1e9999"), ((Map<?, ?>) JsonParser.parse("{\"n\":1e9999}")).get("n"));
  }

  @Test
  void refusesANumberWhoseExponentDoesNotFit() {
    assertThrows(JsonSyntaxException.class, () -> JsonParser.parse("{\"n\":1e99999999999}"));
  }
}
