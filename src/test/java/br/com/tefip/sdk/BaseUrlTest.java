package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class BaseUrlTest {

  @ParameterizedTest
  @CsvSource({
    "http://127.0.0.1:9050, http://127.0.0.1:9050",
    "http://127.0.0.1:9050//, http://127.0.0.1:9050",
    "HTTPS://relay.example.com/t/ABCDE12345/, https://relay.example.com/t/ABCDE12345",
    "http://[::1]:9050/, http://[::1]:9050"
  })
  void keepsSchemeHostPortAndPathWithoutTrailingSlashes(String baseUrl, String expected) {
    assertEquals(expected, BaseUrl.normalize(baseUrl));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "127.0.0.1:9050",
        "ftp://127.0.0.1",
        "http://user:secret@127.0.0.1:9050",
        "http://127.0.0.1:9050?a=1",
        "http://127.0.0.1:9050#a",
        "http://",
        "http:///path",
        "",
        "http://127.0.0.1:9050/a b"
      })
  void refusesABaseUrlItCannotUse(String baseUrl) {
    assertThrows(TefIPValidationException.class, () -> BaseUrl.normalize(baseUrl));
  }

  @Test
  void keepsTheCredentialsOfARefusedBaseUrlOutOfTheMessage() {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class,
            () -> BaseUrl.normalize("http://user:secret@127.0.0.1:9050"));

    assertFalse(exception.getMessage().contains("secret"));
    assertEquals(
        "baseUrl must be an http or https URL with a host and no credentials, query or fragment",
        exception.getMessage());
  }
}
