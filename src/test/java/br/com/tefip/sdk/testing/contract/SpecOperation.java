package br.com.tefip.sdk.testing.contract;

import com.networknt.schema.Schema;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class SpecOperation {

  private final String method;
  private final String path;
  private final Map<String, Schema> requestContent;
  private final boolean bodyRequired;
  private final List<String> queryParameters;
  private final List<String> headerParameters;

  SpecOperation(
      String method,
      String path,
      Map<String, Schema> requestContent,
      boolean bodyRequired,
      List<String> queryParameters,
      List<String> headerParameters) {
    this.method = method;
    this.path = path;
    this.requestContent = requestContent;
    this.bodyRequired = bodyRequired;
    this.queryParameters = queryParameters;
    this.headerParameters = headerParameters;
  }

  public String path() {
    return path;
  }

  public Map<String, Schema> requestContent() {
    return requestContent;
  }

  public boolean bodyRequired() {
    return bodyRequired;
  }

  public List<String> queryParameters() {
    return queryParameters;
  }

  public List<String> headerParameters() {
    return headerParameters;
  }

  int literalSegments() {
    int count = 0;
    for (String segment : segments(path)) {
      count += isParameter(segment) ? 0 : 1;
    }
    return count;
  }

  boolean matches(String requestMethod, String requestPath) {
    if (!method.equals(requestMethod)) {
      return false;
    }
    List<String> template = segments(path);
    List<String> actual = segments(requestPath);
    if (template.size() != actual.size()) {
      return false;
    }
    for (int index = 0; index < template.size(); index++) {
      String expected = template.get(index);
      String segment = actual.get(index);
      boolean match = isParameter(expected) ? !segment.isEmpty() : expected.equals(segment);
      if (!match) {
        return false;
      }
    }
    return true;
  }

  @Override
  public String toString() {
    return method + " " + path;
  }

  private static boolean isParameter(String segment) {
    return segment.startsWith("{");
  }

  private static List<String> segments(String value) {
    return Arrays.asList(value.substring(1).split("/", -1));
  }
}
