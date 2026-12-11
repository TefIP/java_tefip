package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class RequestHeadersTest {

  private static final Map<String, String> NONE = Collections.emptyMap();

  @Test
  void encodesBasicAuthAsUtf8() {
    Map<String, String> headers = RequestHeaders.build("user", "secret-çã", NONE);

    assertEquals("Basic dXNlcjpzZWNyZXQtw6fDow==", headers.get("Authorization"));
  }

  @ParameterizedTest
  @CsvSource(
      value = {"user, ''", "'', secret", "NULL, secret", "user, NULL"},
      nullValues = "NULL")
  void sendsNoAuthorizationWhenACredentialIsMissing(String username, String password) {
    assertFalse(RequestHeaders.build(username, password, NONE).containsKey("Authorization"));
  }

  @Test
  void refusesAUsernameWithAColon() {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class, () -> RequestHeaders.build("us:er", "secret", NONE));

    assertEquals("username must not contain \":\"", exception.getMessage());
  }

  @Test
  void keepsCustomHeaders() {
    Map<String, String> headers =
        RequestHeaders.build(null, null, Collections.singletonMap("X-Store", "1"));

    assertEquals("1", headers.get("X-Store"));
  }

  @ParameterizedTest
  @MethodSource("headersTheRequestCannotCarry")
  void refusesAHeaderTheRequestCannotCarry(String name, String value) {
    assertThrows(
        TefIPValidationException.class,
        () -> RequestHeaders.build(null, null, Collections.singletonMap(name, value)));
  }

  static Stream<Arguments> headersTheRequestCannotCarry() {
    return Stream.of(
        Arguments.of("X-Store", "1\r\nX-Other: 2"),
        Arguments.of("X Store", "1"),
        Arguments.of("", "1"),
        Arguments.of("X-Store", "ção"),
        Arguments.of(null, "1"),
        Arguments.of("X-Store", null));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Host",
        "content-type",
        "Content-Length",
        "Connection",
        "Transfer-Encoding",
        "Expect",
        "X-Caller-Name",
        "Authorization",
        "Keep-Alive",
        "Upgrade",
        "Trailer",
        "Via",
        "Origin",
        "Content-Transfer-Encoding",
        "Access-Control-Request-Headers",
        "Access-Control-Request-Method"
      })
  void refusesAReservedHeaderName(String name) {
    assertThrows(
        TefIPValidationException.class,
        () -> RequestHeaders.build(null, null, Collections.singletonMap(name, "x")));
  }

  @Test
  void keepsTheHeaderValuesOutOfTheValidationMessage() {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class,
            () ->
                RequestHeaders.build(null, null, Collections.singletonMap("X-Token", "secret\n")));

    assertFalse(exception.getMessage().contains("secret"));
  }
}
