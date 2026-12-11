package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PathSegmentTest {

  @Test
  void returnsAPlainSegmentWithTheCharactersThePathAccepts() {
    String value = "PDV-1_a.b~c:d@e!f$g&h'i(j)k*l+m,n;o=p";

    assertEquals(value, PathSegment.plain(value, "referenceId"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"", "PDV 1", "a/b", "a?b", "a#b", "a%b", "Balcão", ".", "..", "PDV-1\n", "PDV\t1"})
  void refusesAPlainSegmentThatNeedsEncoding(String value) {
    TefIPValidationException exception =
        assertThrows(TefIPValidationException.class, () -> PathSegment.plain(value, "referenceId"));

    assertEquals(
        "referenceId must be non-empty, not \".\" or \"..\", without spaces, accents, / ? # or %",
        exception.getMessage());
  }

  @ParameterizedTest
  @CsvSource({
    "Mesa 12/A, Mesa%2012%2FA",
    "Balcão, Balc%C3%A3o",
    "PDV-1, PDV-1",
    "100%, 100%25",
    "a~b_c.d, a~b_c.d",
    "x+y, x%2By"
  })
  void percentEncodesAnEncodedSegment(String value, String expected) {
    assertEquals(expected, PathSegment.encoded(value, "referenceId"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", ".", ".."})
  void refusesAnEncodedSegmentThatIsEmptyOrADotSegment(String value) {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class, () -> PathSegment.encoded(value, "referenceId"));

    assertEquals("referenceId must be non-empty and not \".\" or \"..\"", exception.getMessage());
  }

  @Test
  void refusesTheSaleEntryIdClear() {
    TefIPValidationException exception =
        assertThrows(TefIPValidationException.class, () -> PathSegment.saleEntryId("clear"));

    assertTrue(exception.getMessage().startsWith("id must not be \"clear\""));
  }

  @Test
  void returnsAValidSaleEntryId() {
    assertEquals("item-1", PathSegment.saleEntryId("item-1"));
  }

  @Test
  void refusesASaleEntryIdThatNeedsEncoding() {
    assertThrows(TefIPValidationException.class, () -> PathSegment.saleEntryId("a b"));
  }
}
