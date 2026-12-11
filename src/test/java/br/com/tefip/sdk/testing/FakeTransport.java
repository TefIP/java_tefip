package br.com.tefip.sdk.testing;

import br.com.tefip.sdk.TefIPTransport;
import br.com.tefip.sdk.TransportRequest;
import br.com.tefip.sdk.TransportResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public final class FakeTransport implements TefIPTransport {

  public interface Reply {
    TransportResponse answer() throws IOException;
  }

  private final List<TransportRequest> requests = Collections.synchronizedList(new ArrayList<>());
  private final Deque<Reply> replies = new ArrayDeque<>();

  public static FakeTransport replying(int status, String body) {
    return new FakeTransport().thenReply(status, body);
  }

  public static FakeTransport failing(IOException failure) {
    return new FakeTransport().thenFail(failure);
  }

  public synchronized FakeTransport thenReply(int status, String body) {
    return thenReplyBytes(status, body.getBytes(StandardCharsets.UTF_8));
  }

  public synchronized FakeTransport thenReplyBytes(int status, byte[] body) {
    replies.add(() -> new TransportResponse(status, new ByteArrayInputStream(body)));
    return this;
  }

  public synchronized FakeTransport thenReplyStream(int status, InputStream body) {
    replies.add(() -> new TransportResponse(status, body));
    return this;
  }

  public synchronized FakeTransport thenFail(IOException failure) {
    replies.add(
        () -> {
          throw failure;
        });
    return this;
  }

  public synchronized FakeTransport thenFailWhileReadingBody(int status, IOException failure) {
    replies.add(() -> new TransportResponse(status, new FailingStream(failure)));
    return this;
  }

  @Override
  public TransportResponse send(TransportRequest request) throws IOException {
    requests.add(request);
    return nextReply().answer();
  }

  public List<TransportRequest> requests() {
    synchronized (requests) {
      return new ArrayList<>(requests);
    }
  }

  public TransportRequest onlyRequest() {
    List<TransportRequest> sent = requests();
    if (sent.size() != 1) {
      throw new AssertionError("expected one request but got " + sent.size());
    }
    return sent.get(0);
  }

  public String onlyBodyText() {
    return new String(onlyRequest().getBody().orElse(new byte[0]), StandardCharsets.UTF_8);
  }

  public List<String> targets() {
    List<String> targets = new ArrayList<>();
    for (TransportRequest request : requests()) {
      URI url = URI.create(request.getUrl());
      String query = url.getRawQuery() == null ? "" : "?" + url.getRawQuery();
      targets.add(request.getMethod() + " " + url.getRawPath() + query);
    }
    return targets;
  }

  public String bodyText(int index) {
    return new String(requests().get(index).getBody().orElse(new byte[0]), StandardCharsets.UTF_8);
  }

  private synchronized Reply nextReply() {
    if (replies.isEmpty()) {
      throw new AssertionError("the test gave no reply for this request");
    }
    return replies.size() > 1 ? replies.poll() : replies.peek();
  }
}
