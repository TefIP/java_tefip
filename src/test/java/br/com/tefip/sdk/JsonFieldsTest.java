package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JsonFieldsTest {

  @Test
  void readsRequiredAndOptionalValues() {
    JsonFields json =
        fields(
            "{\"s\":\"a\",\"n\":10.50,\"i\":7,\"t\":true,\"d\":1704067200,\"z\":null,"
                + "\"l\":[\"x\",\"y\"],\"o\":{\"k\":\"v\"}}");

    assertEquals("a", json.text("s"));
    assertEquals(new BigDecimal("10.50"), json.number("n"));
    assertEquals(7L, json.integer("i"));
    assertEquals(7, json.int32("i"));
    assertEquals(true, json.flag("t"));
    assertEquals(Instant.ofEpochSecond(1704067200), json.unixTime("d"));
    assertNull(json.optionalText("z"));
    assertNull(json.optionalText("absent"));
    assertNull(json.nullableText("z"));
    assertNull(json.optionalNumber("absent"));
    assertNull(json.optionalInteger("z"));
    assertNull(json.optionalFlag("absent"));
    assertNull(json.optionalUnixTime("z"));
    assertNull(json.optionalObject("absent"));
    assertEquals(Arrays.asList("x", "y"), json.texts("l"));
    assertEquals("v", json.object("o").text("k"));
  }

  @Test
  void namesAMissingField() {
    ResponseShapeException exception =
        assertThrows(ResponseShapeException.class, () -> fields("{}").text("uptimeSeconds"));

    assertEquals("uptimeSeconds is missing", exception.getMessage());
  }

  @Test
  void requiresANullableFieldToBePresent() {
    ResponseShapeException exception =
        assertThrows(ResponseShapeException.class, () -> fields("{}").nullableText("txid"));

    assertEquals("txid is missing", exception.getMessage());
  }

  @Test
  void namesTheExpectedShapeOfAWrongType() {
    ResponseShapeException exception =
        assertThrows(
            ResponseShapeException.class, () -> fields("{\"nsu\":123}").nullableText("nsu"));

    assertEquals("nsu must be a string", exception.getMessage());
  }

  @Test
  void refusesANullRequiredValue() {
    assertThrows(ResponseShapeException.class, () -> fields("{\"id\":null}").text("id"));
  }

  @Test
  void refusesAFractionalOrOversizedInteger() {
    assertThrows(ResponseShapeException.class, () -> fields("{\"i\":1.5}").integer("i"));
    assertThrows(ResponseShapeException.class, () -> fields("{\"i\":3000000000}").int32("i"));
    assertThrows(ResponseShapeException.class, () -> fields("{\"i\":1e30}").integer("i"));
  }

  @Test
  void prefixesTheFieldsOfANestedObjectWithItsPath() {
    JsonFields summary = fields("{\"summary\":{\"total\":\"x\"}}").object("summary");

    ResponseShapeException exception =
        assertThrows(ResponseShapeException.class, () -> summary.number("total"));

    assertEquals("summary.total must be a number", exception.getMessage());
  }

  @Test
  void readsAListOfObjectsWithTheItemPath() {
    JsonFields json = fields("{\"items\":[{\"id\":\"a\"},{\"id\":1}]}");

    ResponseShapeException exception =
        assertThrows(
            ResponseShapeException.class, () -> json.list("items", item -> item.text("id")));

    assertEquals("items[].id must be a string", exception.getMessage());
  }

  @Test
  void readsATopLevelList() {
    List<String> ids =
        JsonFields.listOf(
            JsonParser.parse("[{\"id\":\"a\"}]"), item -> item.text("id"), "response");

    assertEquals(Collections.singletonList("a"), ids);
  }

  @Test
  void refusesARootThatIsNotAnObject() {
    ResponseShapeException exception =
        assertThrows(
            ResponseShapeException.class, () -> JsonFields.of(JsonParser.parse("[]"), "response"));

    assertEquals("response must be a JSON object", exception.getMessage());
  }

  @Test
  void readsAnEnumThroughItsWireValues() {
    JsonFields json = fields("{\"origin\":\"api\",\"other\":\"robot\"}");

    assertEquals(TransactionOrigin.API, json.choice("origin", TransactionOrigin::fromWire));
    assertNull(json.optionalChoice("absent", TransactionOrigin::fromWire));
    ResponseShapeException exception =
        assertThrows(
            ResponseShapeException.class, () -> json.choice("other", TransactionOrigin::fromWire));
    assertEquals("other has a value the SDK does not know", exception.getMessage());
  }

  @Test
  void readsDetailsGivenAsAnObjectOrAsJsonText() {
    JsonFields json = fields("{\"a\":{\"x\":1},\"b\":\"{\\\"x\\\":1}\",\"c\":\"null\",\"d\":null}");

    assertEquals(Collections.singletonMap("x", BigDecimal.ONE), json.optionalDetails("a"));
    assertEquals(Collections.singletonMap("x", BigDecimal.ONE), json.optionalDetails("b"));
    assertNull(json.optionalDetails("c"));
    assertNull(json.optionalDetails("d"));
    assertNull(json.optionalDetails("absent"));
  }

  @Test
  void refusesDetailsTextThatIsNotAnObject() {
    assertThrows(
        ResponseShapeException.class, () -> fields("{\"a\":\"[1]\"}").optionalDetails("a"));
    assertThrows(ResponseShapeException.class, () -> fields("{\"a\":\"{\"}").optionalDetails("a"));
    assertThrows(ResponseShapeException.class, () -> fields("{\"a\":5}").optionalDetails("a"));
  }

  @Test
  void readsANullableObjectThatMustBePresent() {
    assertNull(fields("{\"details\":null}").nullableObject("details"));
    assertThrows(ResponseShapeException.class, () -> fields("{}").nullableObject("details"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1e9999", "1e-9999", "-1e9999"})
  void refusesAnIntegerWithAnExtremeExponentWithoutExpandingIt(String number) {
    JsonFields json = fields("{\"id\":" + number + "}");

    assertTimeoutPreemptively(
        Duration.ofSeconds(2),
        () -> assertThrows(ResponseShapeException.class, () -> json.integer("id")));
  }

  private static JsonFields fields(String json) {
    return JsonFields.of(JsonParser.parse(json), "response");
  }
}
