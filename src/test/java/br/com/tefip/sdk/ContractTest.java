package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.contract.ContractCall;
import br.com.tefip.sdk.testing.contract.ContractCalls;
import br.com.tefip.sdk.testing.contract.OpenApiSpec;
import br.com.tefip.sdk.testing.contract.SpecOperation;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ContractTest {

  private static final OpenApiSpec SPEC = OpenApiSpec.load();
  private static final ObjectMapper MAPPER =
      new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

  static Stream<String> callNames() {
    return ContractCalls.all().stream().map(ContractCall::name);
  }

  @Test
  void callsEveryOperationOfTheSpec() throws IOException {
    List<SpecOperation> covered = new ArrayList<>();
    for (ContractCall call : ContractCalls.all()) {
      for (TransportRequest request : call.run().requests()) {
        find(request).ifPresent(covered::add);
      }
    }
    List<String> missing =
        SPEC.operations().stream()
            .filter(operation -> !covered.contains(operation))
            .map(SpecOperation::toString)
            .collect(Collectors.toList());

    assertEquals(Collections.emptyList(), missing);
    assertEquals(50, SPEC.operations().size());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("callNames")
  void sendsARequestTheSpecDescribes(String name) throws IOException {
    TransportRequest request = ContractCalls.named(name).run().onlyRequest();
    Optional<SpecOperation> found = find(request);

    assertTrue(found.isPresent(), request + " is not in the spec");
    SpecOperation operation = found.get();
    assertBody(operation, request);
    List<String> unknownQuery = new ArrayList<>(queryNames(request));
    unknownQuery.removeAll(operation.queryParameters());
    assertEquals(Collections.emptyList(), unknownQuery, operation + " query");
    assertEquals(
        Collections.emptyList(), unknownHeaders(operation, request), operation + " headers");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "POST|/transaction|{\"tPag\":\"17\",\"amount\":\"10.50\",\"installments\":1,\"installmentType\":\"single\"}",
        "POST|/transaction|{\"tPag\":\"77\",\"amount\":10.5,\"installments\":1,\"installmentType\":\"single\"}",
        "POST|/card|{\"referenceId\":\"R-1\",\"type\":\"payment\",\"payload\":{\"amount\":10.5,"
            + "\"installmentType\":\"single\",\"installments\":\"1\"}}",
        "POST|/sale/item|{\"id\":\"ITEM-1\"}",
        "POST|/display/text|{\"content\":[{\"line\":{\"content\":\"Olá\"}}],\"backgroundcolour\":\"white\"}"
      })
  void rejectsABodyTheSpecDoesNotDescribe(String method, String path, String json)
      throws IOException {
    Schema schema = SPEC.find(method, path).get().requestContent().get("application/json");

    assertFalse(schema.validate(MAPPER.readTree(json)).isEmpty());
  }

  @Test
  void readsTheContentTypesTheTerminalAccepts() {
    assertEquals(
        Collections.singleton("application/text"),
        SPEC.find("POST", "/print/xml").get().requestContent().keySet());
    assertEquals(
        Collections.singleton("text/plain"),
        SPEC.find("POST", "/print/acbr").get().requestContent().keySet());
    assertEquals(
        Arrays.asList("application/json", "application/octet-stream"),
        new ArrayList<>(SPEC.find("POST", "/display/image").get().requestContent().keySet()));
    assertEquals("/sale/item/clear", SPEC.find("DELETE", "/sale/item/clear").get().path());
    assertEquals("/sale/item/{itemId}", SPEC.find("DELETE", "/sale/item/ITEM-1").get().path());
    assertFalse(SPEC.find("POST", "/transaction/PDV-1/reversal/").isPresent());
    assertTrue(SPEC.find("POST", "/card").get().bodyRequired());
    assertFalse(SPEC.find("POST", "/sale/finalize").get().bodyRequired());
  }

  private static Optional<SpecOperation> find(TransportRequest request) {
    return SPEC.find(request.getMethod(), URI.create(request.getUrl()).getRawPath());
  }

  private static void assertBody(SpecOperation operation, TransportRequest request)
      throws IOException {
    if (!request.getBody().isPresent()) {
      assertFalse(
          request.getContentType().isPresent(), operation + " has a content type without a body");
      assertFalse(operation.bodyRequired(), operation + " requires a body");
      return;
    }
    String contentType = request.getContentType().orElse("");
    assertTrue(
        operation.requestContent().containsKey(contentType),
        contentType + " is not a request content type of " + operation);
    Schema schema = operation.requestContent().get(contentType);
    if (schema == null) {
      return;
    }
    JsonNode body = MAPPER.readTree(request.getBody().get());
    List<Error> errors = schema.validate(body);
    assertEquals(Collections.emptyList(), describe(errors), operation + " body: " + body);
  }

  private static List<String> describe(List<Error> errors) {
    return errors.stream().map(Error::toString).collect(Collectors.toList());
  }

  private static List<String> queryNames(TransportRequest request) throws IOException {
    String query = URI.create(request.getUrl()).getRawQuery();
    List<String> names = new ArrayList<>();
    if (query == null) {
      return names;
    }
    for (String pair : query.split("&")) {
      names.add(URLDecoder.decode(pair.split("=", 2)[0], "UTF-8"));
    }
    return names;
  }

  private static List<String> unknownHeaders(SpecOperation operation, TransportRequest request) {
    List<String> allowed = new ArrayList<>();
    for (String name : operation.headerParameters()) {
      allowed.add(name.toLowerCase(Locale.ROOT));
    }
    List<String> unknown = new ArrayList<>();
    for (String name : request.getHeaders().keySet()) {
      String lower = name.toLowerCase(Locale.ROOT);
      if (!lower.equals("authorization") && !allowed.contains(lower)) {
        unknown.add(name);
      }
    }
    return unknown;
  }
}
