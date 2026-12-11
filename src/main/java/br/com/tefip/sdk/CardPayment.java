package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Map;

/**
 * The payload of a payment card: what the operator charges later from the queue. Queuing it charges
 * nothing.
 */
public final class CardPayment {

  private final BigDecimal amount;
  private final CardPaymentType paymentType;
  private final int installments;
  private final InstallmentType installmentType;
  private final Map<String, Object> details;

  private CardPayment(Builder builder) {
    amount = builder.amount;
    paymentType = builder.paymentType;
    installments = builder.installments;
    installmentType = builder.installmentType;
    details = builder.details;
  }

  /**
   * Starts a payment.
   *
   * @param amount the amount in BRL: positive, below 100000000000, at most 2 decimals
   * @return the builder
   */
  public static Builder builder(BigDecimal amount) {
    return new Builder(amount);
  }

  void write(JsonWriter json) {
    json.number("amount", amount)
        .optionalString("tPag", paymentType == null ? null : paymentType.wire())
        .integer("installments", installments)
        .string("installmentType", installmentType.wire())
        .optionalTree("details", details);
  }

  @Override
  public String toString() {
    return ModelText.of("CardPayment").add("paymentType", paymentType).toString();
  }

  /** Builds a {@link CardPayment}. */
  public static final class Builder {

    private final BigDecimal amount;
    private CardPaymentType paymentType;
    private int installments = 1;
    private InstallmentType installmentType = InstallmentType.SINGLE;
    private Map<String, Object> details;

    private Builder(BigDecimal amount) {
      this.amount = ChargeAmount.check(Check.required(amount, "payload.amount"), "payload.amount");
    }

    /**
     * How the customer pays. Left out, the operator chooses it on the terminal.
     *
     * @param type the payment type
     * @return this builder
     */
    public Builder paymentType(CardPaymentType type) {
      paymentType = Check.required(type, "paymentType");
      return this;
    }

    public Builder installments(int count) {
      installments = Check.atLeastOne(count, "installments");
      return this;
    }

    public Builder installmentType(InstallmentType type) {
      installmentType = Check.required(type, "installmentType");
      return this;
    }

    /**
     * Extra data stored with the charge.
     *
     * @param values text, numbers, booleans, null, lists and maps with text keys
     * @return this builder
     */
    public Builder details(Map<String, ?> values) {
      details = JsonDetails.from(Check.required(values, "details"), "details");
      return this;
    }

    public CardPayment build() {
      if (installmentType != InstallmentType.SINGLE && paymentType == null) {
        throw new TefIPValidationException(
            "paymentType is required with installmentType " + installmentType.wire());
      }
      return new CardPayment(this);
    }
  }
}
