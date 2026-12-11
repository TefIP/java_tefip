package br.com.tefip.sdk;

import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * An order for the terminal's queue ({@code POST /card}), created through one factory per card
 * type. The operator runs it later; queuing a payment charges nothing. {@link #toString()} shows
 * only the type.
 */
public final class CardRequest {

  private static final int LONGEST_REFERENCE_ID = 64;
  private static final int LONGEST_DESCRIPTION = 80;

  private final String referenceId;
  private final CardType type;
  private final String description;
  private final Consumer<JsonWriter> writePayload;

  private CardRequest(
      String referenceId, CardType type, String description, Consumer<JsonWriter> writePayload) {
    this.referenceId = referenceId;
    this.type = type;
    this.description = description;
    this.writePayload = writePayload;
  }

  /**
   * A payment.
   *
   * @param referenceId the id of the order, unique on the terminal: at most 64 characters, not
   *     empty, {@code .} or {@code ..}
   * @param payment what to charge
   * @return the order
   */
  public static CardRequest payment(String referenceId, CardPayment payment) {
    return create(referenceId, CardType.PAYMENT, Check.required(payment, "payment")::write);
  }

  /**
   * A reversal of the charge of a payment card.
   *
   * @param referenceId the id of the order
   * @param cardReferenceId the reference id of the payment card
   * @return the order
   */
  public static CardRequest reversalOfCard(String referenceId, String cardReferenceId) {
    return create(referenceId, CardType.REVERSAL, text("cardReferenceId", cardReferenceId));
  }

  /**
   * A reversal of a stored transaction.
   *
   * @param referenceId the id of the order
   * @param transactionReferenceId the reference id of the transaction
   * @return the order
   */
  public static CardRequest reversalOfTransaction(
      String referenceId, String transactionReferenceId) {
    return create(
        referenceId, CardType.REVERSAL, text("transactionReferenceId", transactionReferenceId));
  }

  public static CardRequest printText(String referenceId, List<TextLine> lines) {
    List<TextLine> copy = Check.nonEmptyCopy(lines, "content");
    return create(
        referenceId, CardType.PRINT_TEXT, json -> TextLine.writeAll(json, "content", copy));
  }

  public static CardRequest printImage(String referenceId, byte[] image) {
    String base64 = Base64.getEncoder().encodeToString(Call.nonEmpty(image, "image"));
    return create(referenceId, CardType.PRINT_IMAGE, text("image", base64));
  }

  public static CardRequest printXml(String referenceId, String xml) {
    return create(referenceId, CardType.PRINT_XML, text("xml", xml));
  }

  public static CardRequest printAcbr(String referenceId, String content) {
    return create(referenceId, CardType.PRINT_ACBR, text("content", content));
  }

  public static CardRequest ask(String referenceId, AskRequest request) {
    return create(referenceId, CardType.ASK, Check.required(request, "request")::write);
  }

  public static CardRequest askForm(String referenceId, AskFormRequest form) {
    return create(referenceId, CardType.ASK_FORM, Check.required(form, "form")::write);
  }

  public static CardRequest notification(String referenceId, NotificationRequest notification) {
    return create(
        referenceId, CardType.NOTIFICATION, Check.required(notification, "notification")::write);
  }

  public static CardRequest displayText(String referenceId, DisplayTextRequest text) {
    return create(referenceId, CardType.DISPLAY_TEXT, Check.required(text, "text")::write);
  }

  public static CardRequest displayImage(String referenceId, DisplayImageRequest image) {
    return create(referenceId, CardType.DISPLAY_IMAGE, Check.required(image, "image")::write);
  }

  /**
   * Adds the text the operator sees on the card.
   *
   * @param text at most 80 characters
   * @return a copy of this order with the description
   */
  public CardRequest withDescription(String text) {
    if (text != null && text.length() > LONGEST_DESCRIPTION) {
      throw new TefIPValidationException("description must have at most 80 characters");
    }
    return new CardRequest(referenceId, type, text, writePayload);
  }

  public String getReferenceId() {
    return referenceId;
  }

  public CardType getType() {
    return type;
  }

  public Optional<String> getDescription() {
    return Optional.ofNullable(description);
  }

  void write(JsonWriter json) {
    json.string("referenceId", referenceId)
        .string("type", type.wire())
        .optionalString("description", description)
        .object("payload", writePayload);
  }

  @Override
  public String toString() {
    return "CardRequest{type=" + type + "}";
  }

  private static CardRequest create(
      String referenceId, CardType type, Consumer<JsonWriter> payload) {
    PathSegment.encoded(referenceId, "referenceId");
    if (referenceId.length() > LONGEST_REFERENCE_ID) {
      throw new TefIPValidationException("referenceId must have at most 64 characters");
    }
    return new CardRequest(referenceId, type, null, payload);
  }

  private static Consumer<JsonWriter> text(String name, String value) {
    if (value == null || value.isEmpty()) {
      throw new TefIPValidationException(name + " must not be empty");
    }
    return json -> json.string(name, value);
  }
}
