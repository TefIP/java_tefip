package br.com.tefip.sdk;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

final class Call {

  enum Kind {
    QUERY,
    MOVES_MONEY,
    WAITS_FOR_PERSON
  }

  static final String JSON = "application/json";
  static final String OCTET_STREAM = "application/octet-stream";

  private final String method;
  private final String path;
  private final Kind kind;
  private final String query;
  private final byte[] body;
  private final String contentType;
  private final Map<String, String> headers;

  private Call(
      String method,
      String path,
      Kind kind,
      String query,
      byte[] body,
      String contentType,
      Map<String, String> headers) {
    this.method = method;
    this.path = path;
    this.kind = kind;
    this.query = query;
    this.body = body;
    this.contentType = contentType;
    this.headers = headers;
  }

  static Call of(String method, String path) {
    return new Call(
        method, path, Kind.QUERY, "", null, null, Collections.<String, String>emptyMap());
  }

  Call withJson(byte[] json) {
    return withBody(json, JSON);
  }

  Call withBody(byte[] content, String type) {
    return new Call(method, path, kind, query, content, type, headers);
  }

  Call withKind(Kind newKind) {
    return new Call(method, path, newKind, query, body, contentType, headers);
  }

  Call withHeader(String name, String value) {
    if (value == null) {
      return this;
    }
    Map<String, String> copy = new LinkedHashMap<>(headers);
    copy.put(name, value);
    return new Call(method, path, kind, query, body, contentType, copy);
  }

  Call withQuery(String name, String value) {
    if (value == null) {
      return this;
    }
    String pair = name + "=" + PathSegment.percentEncoded(value);
    String joined = query.isEmpty() ? "?" + pair : query + "&" + pair;
    return new Call(method, path, kind, joined, body, contentType, headers);
  }

  static byte[] utf8(String text, String field) {
    if (text == null || text.isEmpty()) {
      throw new TefIPValidationException(field + " must not be empty");
    }
    return text.getBytes(StandardCharsets.UTF_8);
  }

  static byte[] nonEmpty(byte[] bytes, String field) {
    if (bytes == null || bytes.length == 0) {
      throw new TefIPValidationException(field + " must not be empty");
    }
    return bytes.clone();
  }

  String method() {
    return method;
  }

  String target() {
    return path + query;
  }

  Kind kind() {
    return kind;
  }

  boolean movesMoney() {
    return kind == Kind.MOVES_MONEY;
  }

  byte[] body() {
    return body;
  }

  String contentType() {
    return contentType;
  }

  Map<String, String> headers() {
    return headers;
  }
}
