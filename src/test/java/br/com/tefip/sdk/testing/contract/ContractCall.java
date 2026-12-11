package br.com.tefip.sdk.testing.contract;

import br.com.tefip.sdk.TefIPClient;
import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import java.io.IOException;
import java.util.function.Consumer;

public final class ContractCall {

  public interface Send {
    void to(TefIPClient client) throws IOException;
  }

  private final String name;
  private final Consumer<FakeTransport> reply;
  private final Send send;

  ContractCall(String name, Consumer<FakeTransport> reply, Send send) {
    this.name = name;
    this.reply = reply;
    this.send = send;
  }

  public String name() {
    return name;
  }

  public FakeTransport run() throws IOException {
    FakeTransport transport = new FakeTransport();
    reply.accept(transport);
    TefIPClient client =
        TefIPClient.builder()
            .baseUrl(DeviceFixtures.BASE_URL)
            .credentials(DeviceFixtures.USERNAME, DeviceFixtures.PASSWORD)
            .transport(transport)
            .build();
    send.to(client);
    return transport;
  }

  @Override
  public String toString() {
    return name;
  }
}
