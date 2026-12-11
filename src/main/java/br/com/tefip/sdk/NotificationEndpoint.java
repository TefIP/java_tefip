package br.com.tefip.sdk;

import java.time.Duration;

/**
 * Notifications of the operating system: {@code POST /notification}. Builds without notifications
 * answer HTTP 501.
 */
public final class NotificationEndpoint {

  private final Requester requester;

  NotificationEndpoint(Requester requester) {
    this.requester = requester;
  }

  public SuccessResponse post(NotificationRequest notification) {
    return post(notification, null);
  }

  public SuccessResponse post(NotificationRequest notification, Duration timeout) {
    NotificationRequest checked = Check.required(notification, "notification");
    Call call = Call.of("POST", "/notification").withJson(JsonWriter.objectBytes(checked::write));
    return requester.json(call, timeout, SuccessResponse::read);
  }
}
