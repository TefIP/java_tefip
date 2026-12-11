package br.com.tefip.sdk;

import java.time.Duration;

/**
 * Prints a document sent as UTF-8 text: the NF-e or NFC-e XML ({@code POST /print/xml}) or an ACBr
 * document ({@code POST /print/acbr}).
 */
public final class PrintDocumentEndpoint {

  private final Requester requester;
  private final String path;
  private final String contentType;

  PrintDocumentEndpoint(Requester requester, String path, String contentType) {
    this.requester = requester;
    this.path = path;
    this.contentType = contentType;
  }

  public SuccessResponse post(String document) {
    return post(document, null);
  }

  public SuccessResponse post(String document, Duration timeout) {
    Call call = Call.of("POST", path).withBody(Call.utf8(document, "document"), contentType);
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
