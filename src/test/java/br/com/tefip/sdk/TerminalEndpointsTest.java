package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TerminalEndpointsTest {

  @Test
  void readsTheStatus() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    TerminalStatus status = client(transport).status().get();

    assertEquals("ok", status.getStatus());
    assertEquals(42L, status.getUptimeSeconds());
    assertEquals("2026-01-02T03:04:05.000Z", status.getStartedAt());
  }

  @Test
  void readsTheInfo() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.INFO);

    TerminalInfo info = client(transport).info().get();

    assertEquals(DeviceFixtures.BASE_URL + "/info", transport.onlyRequest().getUrl());
    assertEquals("TEF IP", info.getAppName());
    assertEquals("1.9.0", info.getVersion());
    assertEquals("31", info.getBuild());
    assertEquals("android", info.getPlatform());
    assertEquals("pt_BR", info.getLocale());
    assertEquals("America/Sao_Paulo", info.getTimeZone());
    assertEquals("release", info.getMode());
    assertTrue(info.isActive());
    assertFalse(info.isBusy());
  }

  @Test
  void restartsTheApp() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.STATUS);

    client(transport).restart().post();

    assertEquals("POST", transport.onlyRequest().getMethod());
    assertEquals(DeviceFixtures.BASE_URL + "/restart", transport.onlyRequest().getUrl());
    assertEquals(Optional.empty(), transport.onlyRequest().getBody());
  }

  @Test
  void sendsANotification() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    SuccessResponse response =
        client(transport).notification().post(NotificationRequest.of("Pedido pronto", "Mesa 12"));

    assertEquals(DeviceFixtures.BASE_URL + "/notification", transport.onlyRequest().getUrl());
    assertEquals(
        Json.of("{'title':'Pedido pronto','message':'Mesa 12'}"), transport.onlyBodyText());
    assertEquals("Operação realizada com sucesso", response.getMessage());
  }

  @Test
  void refusesANotificationWithoutText() {
    assertThrows(TefIPValidationException.class, () -> NotificationRequest.of(null, "Mesa 12"));
    assertThrows(TefIPValidationException.class, () -> NotificationRequest.of("Pedido", null));
  }

  @Test
  void reportsABuildWithoutNotifications() {
    FakeTransport transport =
        FakeTransport.replying(501, Json.of("{'code':501,'message':'Notificações indisponíveis'}"));

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () -> client(transport).notification().post(NotificationRequest.of("a", "b")));

    assertEquals(501, exception.getStatusCode());
  }

  @Test
  void comparesTheReadValues() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.INFO);
    TefIPClient client = client(transport);

    assertEquals(client.info().get(), client.info().get());
    assertTrue(client.info().get().toString().startsWith("TerminalInfo{appName=TEF IP"));
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
