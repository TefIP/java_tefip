package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import br.com.tefip.sdk.testing.LocalServer;
import br.com.tefip.sdk.testing.LogFixtures;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class LogStreamServerTest {

  private final LocalServer server = LocalServer.start();

  @AfterEach
  void stopServer() {
    server.close();
  }

  @Test
  void keepsStreamingPastTheClientTimeout() throws Exception {
    server.on(
        "/logs/stream",
        server.stream(LogFixtures.padding() + "\n" + LogFixtures.FIRST_EVENT + "\n\n"));
    TefIPClient client =
        TefIPClient.builder().baseUrl(server.baseUrl()).timeout(Duration.ofMillis(500)).build();

    LogStream stream = client.log().stream();

    assertEquals(1L, stream.next().getId());
    CompletableFuture<Boolean> next = CompletableFuture.supplyAsync(stream::hasNext);
    Thread.sleep(1500);
    assertFalse(next.isDone());
    stream.close();
    assertFalse(next.get(5, TimeUnit.SECONDS));
  }

  @Test
  void closesFromAnotherThreadWhileWaitingForAnEntry() {
    server.on("/logs/stream", server.stream(LogFixtures.HEARTBEAT + "\n\n"));
    TefIPClient client = TefIPClient.builder().baseUrl(server.baseUrl()).build();
    LogStream stream = client.log().stream();
    CompletableFuture.runAsync(
        () -> {
          sleep(300);
          stream.close();
        });

    boolean more = assertTimeoutPreemptively(Duration.ofSeconds(5), stream::hasNext);

    assertFalse(more);
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }
}
