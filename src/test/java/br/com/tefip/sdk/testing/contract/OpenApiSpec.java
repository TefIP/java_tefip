package br.com.tefip.sdk.testing.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

public final class OpenApiSpec {

  private static final List<String> METHODS =
      Arrays.asList("get", "post", "put", "patch", "delete");
  private static final List<String> DROPPED_KEYWORDS =
      Arrays.asList("example", "examples", "discriminator", "xml");
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

  private final ObjectNode document;
  private final ObjectNode definitions = NODES.objectNode();
  private final SchemaRegistry registry =
      SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
  private final List<SpecOperation> operations;
  private int schemaCount;

  private OpenApiSpec(ObjectNode document) {
    this.document = document;
    inlinePathReferences(document);
    Iterator<Map.Entry<String, JsonNode>> schemas =
        document.path("components").path("schemas").fields();
    while (schemas.hasNext()) {
      Map.Entry<String, JsonNode> schema = schemas.next();
      definitions.set(schema.getKey(), toJsonSchema(schema.getValue().deepCopy()));
    }
    operations = Collections.unmodifiableList(readOperations());
  }

  public static OpenApiSpec load() {
    try (InputStream in = OpenApiSpec.class.getResourceAsStream("/contract/openapi.bundle.yaml")) {
      if (in == null) {
        throw new IllegalStateException(
            "contract/openapi.bundle.yaml is missing: run scripts/sync-openapi.sh");
      }
      Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
      LoaderOptions options = new LoaderOptions();
      options.setCodePointLimit(16 * 1024 * 1024);
      Object tree = new Yaml(new SafeConstructor(options)).load(reader);
      return new OpenApiSpec((ObjectNode) MAPPER.valueToTree(tree));
    } catch (IOException exception) {
      throw new IllegalStateException("could not read the OpenAPI bundle", exception);
    }
  }

  public List<SpecOperation> operations() {
    return operations;
  }

  public Optional<SpecOperation> find(String method, String path) {
    return operations.stream()
        .filter(operation -> operation.matches(method, path))
        .max(Comparator.comparingInt(SpecOperation::literalSegments));
  }

  private List<SpecOperation> readOperations() {
    List<SpecOperation> found = new ArrayList<>();
    Iterator<Map.Entry<String, JsonNode>> paths = document.path("paths").fields();
    while (paths.hasNext()) {
      Map.Entry<String, JsonNode> path = paths.next();
      for (String method : METHODS) {
        JsonNode operation = path.getValue().get(method);
        if (operation != null) {
          found.add(operationOf(method, path.getKey(), path.getValue(), operation));
        }
      }
    }
    return found;
  }

  private SpecOperation operationOf(String method, String path, JsonNode item, JsonNode operation) {
    List<JsonNode> parameters = new ArrayList<>(parametersOf(item));
    parameters.addAll(parametersOf(operation));
    JsonNode body = operation.has("requestBody") ? resolve(operation.get("requestBody")) : null;
    return new SpecOperation(
        method.toUpperCase(Locale.ROOT),
        path,
        requestContentOf(body),
        body != null && body.path("required").asBoolean(false),
        namesIn(parameters, "query"),
        namesIn(parameters, "header"));
  }

  private List<JsonNode> parametersOf(JsonNode owner) {
    List<JsonNode> parameters = new ArrayList<>();
    for (JsonNode parameter : owner.path("parameters")) {
      parameters.add(resolve(parameter));
    }
    return parameters;
  }

  private static List<String> namesIn(List<JsonNode> parameters, String location) {
    List<String> names = new ArrayList<>();
    for (JsonNode parameter : parameters) {
      if (location.equals(parameter.path("in").asText())) {
        names.add(parameter.path("name").asText());
      }
    }
    return Collections.unmodifiableList(names);
  }

  private Map<String, Schema> requestContentOf(JsonNode body) {
    Map<String, Schema> content = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    if (body == null) {
      return content;
    }
    Iterator<Map.Entry<String, JsonNode>> media = body.path("content").fields();
    while (media.hasNext()) {
      Map.Entry<String, JsonNode> entry = media.next();
      JsonNode schema = entry.getValue().get("schema");
      boolean json = entry.getKey().endsWith("json") && schema != null;
      content.put(entry.getKey(), json ? build(schema) : null);
    }
    return content;
  }

  private JsonNode resolve(JsonNode node) {
    JsonNode reference = node.get("$ref");
    return reference == null ? node : pointer(reference.asText());
  }

  private void inlinePathReferences(JsonNode node) {
    if (node.isArray()) {
      for (JsonNode item : node) {
        inlinePathReferences(item);
      }
      return;
    }
    if (!node.isObject()) {
      return;
    }
    ObjectNode owner = (ObjectNode) node;
    List<String> keys = new ArrayList<>();
    owner.fieldNames().forEachRemaining(keys::add);
    for (String key : keys) {
      JsonNode child = owner.get(key);
      boolean pathReference =
          child.isObject()
              && child.size() == 1
              && child.has("$ref")
              && child.get("$ref").asText().startsWith("#/paths/");
      if (pathReference) {
        owner.set(key, pointer(child.get("$ref").asText()).deepCopy());
      }
      inlinePathReferences(owner.get(key));
    }
  }

  private JsonNode pointer(String reference) {
    JsonNode target = document;
    for (String segment : reference.replaceFirst("^#/", "").split("/")) {
      String name = decode(segment).replace("~1", "/").replace("~0", "~");
      target = target.isArray() ? target.get(Integer.parseInt(name)) : target.get(name);
    }
    return target;
  }

  private static String decode(String segment) {
    try {
      return URLDecoder.decode(segment.replace("+", "%2B"), "UTF-8");
    } catch (IOException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private Schema build(JsonNode schema) {
    JsonNode converted = toJsonSchema(schema.deepCopy());
    ObjectNode root = NODES.objectNode();
    if (converted.has("$ref")) {
      root.set("allOf", NODES.arrayNode().add(converted));
    } else {
      root.setAll((ObjectNode) converted);
    }
    root.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    root.set("$defs", definitions.deepCopy());
    schemaCount++;
    SchemaLocation location =
        SchemaLocation.of("https://contract.tefip.test/schema/" + schemaCount);
    return registry.getSchema(location, root);
  }

  private static JsonNode toJsonSchema(JsonNode node) {
    if (node.isArray()) {
      ArrayNode array = (ArrayNode) node;
      for (int index = 0; index < array.size(); index++) {
        array.set(index, toJsonSchema(array.get(index)));
      }
      return array;
    }
    if (!node.isObject()) {
      return node;
    }
    ObjectNode schema = (ObjectNode) node;
    List<String> keys = new ArrayList<>();
    schema.fieldNames().forEachRemaining(keys::add);
    for (String key : keys) {
      if (DROPPED_KEYWORDS.contains(key)) {
        schema.remove(key);
      } else if (key.equals("$ref")) {
        schema.put(key, schema.get(key).asText().replace("#/components/schemas/", "#/$defs/"));
      } else if (key.equals("properties")) {
        ObjectNode properties = (ObjectNode) schema.get(key);
        List<String> names = new ArrayList<>();
        properties.fieldNames().forEachRemaining(names::add);
        for (String name : names) {
          properties.set(name, toJsonSchema(properties.get(name)));
        }
      } else {
        schema.set(key, toJsonSchema(schema.get(key)));
      }
    }
    if (schema.has("properties") && !schema.has("additionalProperties")) {
      schema.put("unevaluatedProperties", false);
    }
    return nullable(schema);
  }

  private static JsonNode nullable(ObjectNode schema) {
    JsonNode flag = schema.remove("nullable");
    if (flag == null || !flag.asBoolean()) {
      return schema;
    }
    if (schema.get("enum") instanceof ArrayNode) {
      ((ArrayNode) schema.get("enum")).addNull();
    }
    JsonNode type = schema.get("type");
    if (type != null && type.isTextual()) {
      schema.set("type", NODES.arrayNode().add(type.asText()).add("null"));
      return schema;
    }
    ObjectNode either = NODES.objectNode();
    either.set("anyOf", NODES.arrayNode().add(schema).add(NODES.objectNode().put("type", "null")));
    return either;
  }
}
