package br.com.tefip.sdk;

import java.io.IOException;

final class HttpUrlConnectionTransport implements TefIPTransport {

  @Override
  public TransportResponse send(TransportRequest request) throws IOException {
    Exchange exchange =
        request.isMoneyCall() || request.getMethod().equals("PATCH")
            ? new SocketExchange(request)
            : new UrlConnectionExchange(request);
    return exchange.run(request.getTimeout().orElse(null));
  }
}
