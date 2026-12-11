package br.com.tefip.sdk;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

final class BaseUrl {

  private BaseUrl() {}

  static String normalize(String baseUrl) {
    URI uri = parse(baseUrl);
    String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
    boolean httpScheme = scheme.equals("http") || scheme.equals("https");
    boolean plain =
        uri.getRawUserInfo() == null && uri.getRawQuery() == null && uri.getRawFragment() == null;
    if (!httpScheme || uri.getHost() == null || !plain) {
      throw refused();
    }
    String path = uri.getRawPath() == null ? "" : uri.getRawPath();
    return scheme + "://" + uri.getRawAuthority() + trimTrailingSlashes(path);
  }

  private static URI parse(String baseUrl) {
    if (baseUrl == null) {
      throw refused();
    }
    try {
      return new URI(baseUrl);
    } catch (URISyntaxException exception) {
      throw refused();
    }
  }

  private static String trimTrailingSlashes(String path) {
    int end = path.length();
    while (end > 0 && path.charAt(end - 1) == '/') {
      end--;
    }
    return path.substring(0, end);
  }

  private static TefIPValidationException refused() {
    return new TefIPValidationException(
        "baseUrl must be an http or https URL with a host and no credentials, query or fragment");
  }
}
