package br.com.tefip.sdk;

import java.util.Arrays;

/** A notification shown by the terminal's operating system. */
public final class NotificationRequest {

  private final String title;
  private final String message;

  private NotificationRequest(String title, String message) {
    this.title = title;
    this.message = message;
  }

  /**
   * Creates a notification.
   *
   * @param title the title
   * @param message the text under the title
   * @return the notification
   */
  public static NotificationRequest of(String title, String message) {
    return new NotificationRequest(Check.text(title, "title"), Check.text(message, "message"));
  }

  public String getTitle() {
    return title;
  }

  public String getMessage() {
    return message;
  }

  void write(JsonWriter json) {
    json.string("title", title).string("message", message);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof NotificationRequest
        && Arrays.equals(values(), ((NotificationRequest) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("NotificationRequest").add("title", title).toString();
  }

  private Object[] values() {
    return new Object[] {title, message};
  }
}
