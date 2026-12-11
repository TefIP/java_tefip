package br.com.tefip.sdk.testing.endtoend;

import br.com.tefip.sdk.TefIPClient;
import java.io.Closeable;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;

public final class RealTerminal {

  public static final String URL_VARIABLE = "TEFIP_E2E_URL";
  public static final String USERNAME_VARIABLE = "TEFIP_E2E_USERNAME";
  public static final String PASSWORD_VARIABLE = "TEFIP_E2E_PASSWORD";
  public static final String BUSY_VARIABLE = "TEFIP_E2E_BUSY";
  public static final String ALLOW_LOCAL_TEFIP_VARIABLE = "TEFIP_E2E_ALLOW_PORT_9050";
  public static final String RELAY_VARIABLE = "TEFIP_E2E_RELAY";
  public static final int FORBIDDEN_PORT = 9050;
  public static final Duration TIMEOUT = Duration.ofSeconds(10);

  private RealTerminal() {}

  public static TefIPClient client() {
    return TefIPClient.builder()
        .baseUrl(configuredUrl())
        .credentials(variable(USERNAME_VARIABLE), variable(PASSWORD_VARIABLE))
        .timeout(TIMEOUT)
        .build();
  }

  public static TefIPClient anonymousClient() {
    return TefIPClient.builder().baseUrl(configuredUrl()).timeout(TIMEOUT).build();
  }

  public static String checked(String url, boolean localTefIPAllowed) {
    URI target = URI.create(url);
    int port = target.getPort() >= 0 ? target.getPort() : defaultPort(target);
    if (port == FORBIDDEN_PORT && !localTefIPAllowed) {
      throw new IllegalStateException(
          "The end-to-end tests never run against port "
              + FORBIDDEN_PORT
              + ": that is the TEF IP of this machine (set "
              + ALLOW_LOCAL_TEFIP_VARIABLE
              + "=1 only for an emulator)");
    }
    return url;
  }

  public static boolean throughRelay() {
    return "1".equals(System.getenv(RELAY_VARIABLE));
  }

  public static Thread closeAfter(Closeable stream, Duration limit) {
    Thread closer =
        new Thread(
            () -> {
              try {
                Thread.sleep(limit.toMillis());
                stream.close();
              } catch (InterruptedException | IOException exception) {
                Thread.currentThread().interrupt();
              }
            },
            "e2e-stream-deadline");
    closer.setDaemon(true);
    closer.start();
    return closer;
  }

  private static String configuredUrl() {
    return checked(
        System.getenv(URL_VARIABLE), "1".equals(System.getenv(ALLOW_LOCAL_TEFIP_VARIABLE)));
  }

  private static int defaultPort(URI target) {
    return "https".equalsIgnoreCase(target.getScheme()) ? 443 : 80;
  }

  private static String variable(String name) {
    String value = System.getenv(name);
    return value == null ? "" : value;
  }
}
