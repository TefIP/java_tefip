package br.com.tefip.sdk;

import java.time.Duration;

/** Shows an image on the terminal screen: {@code POST /display/image}. */
public final class DisplayImageEndpoint {

  private static final String PATH = "/display/image";

  private final Requester requester;

  DisplayImageEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SuccessResponse post(byte[] image) {
    return post(image, true, null);
  }

  public SuccessResponse post(byte[] image, boolean showCloseButton) {
    return post(image, showCloseButton, null);
  }

  /**
   * Sends the image bytes.
   *
   * @param image the image file, not empty
   * @param showCloseButton whether the screen has a close button
   * @param timeout the time limit; the client timeout when {@code null}
   * @return the terminal's confirmation
   */
  public SuccessResponse post(byte[] image, boolean showCloseButton, Duration timeout) {
    Call call =
        Call.of("POST", PATH)
            .withBody(Call.nonEmpty(image, "image"), Call.OCTET_STREAM)
            .withQuery("showCloseButton", showCloseButton ? null : "false");
    return requester.json(call, timeout, SuccessResponse::read);
  }

  public SuccessResponse postSource(DisplayImageRequest request) {
    return postSource(request, null);
  }

  /**
   * Sends the address or the base64 of the image.
   *
   * @param request the image source
   * @param timeout the time limit; the client timeout when {@code null}
   * @return the terminal's confirmation
   */
  public SuccessResponse postSource(DisplayImageRequest request, Duration timeout) {
    DisplayImageRequest checked = Check.required(request, "request");
    Call call = Call.of("POST", PATH).withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
