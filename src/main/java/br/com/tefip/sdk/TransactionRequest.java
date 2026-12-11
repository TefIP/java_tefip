package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * A charge for {@code POST /transaction}. {@link #toString()} shows only the type: the amount, the
 * reference and the details stay out of logs.
 */
public final class TransactionRequest {

  private final TransactionType type;
  private final BigDecimal amount;
  private final String referenceId;
  private final int installments;
  private final InstallmentType installmentType;
  private final Map<String, Object> details;

  private TransactionRequest(Builder builder) {
    type = builder.type;
    amount = builder.amount;
    referenceId = builder.referenceId;
    installments = builder.installments;
    installmentType = builder.installmentType;
    details = builder.details;
  }

  /**
   * Starts a charge.
   *
   * @param type how the customer pays
   * @param amount the amount in BRL: positive, below 100000000000, at most 2 decimals; it is sent
   *     exactly as given, never rounded
   * @return the builder
   */
  public static Builder builder(TransactionType type, BigDecimal amount) {
    return new Builder(type, amount);
  }

  public TransactionType getType() {
    return type;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public Optional<String> getReferenceId() {
    return Optional.ofNullable(referenceId);
  }

  public int getInstallments() {
    return installments;
  }

  public InstallmentType getInstallmentType() {
    return installmentType;
  }

  public Optional<Map<String, Object>> getDetails() {
    return Optional.ofNullable(details);
  }

  void write(JsonWriter json) {
    json.string("tPag", type.wire())
        .number("amount", amount)
        .integer("installments", installments)
        .string("installmentType", installmentType.wire())
        .optionalString("referenceId", referenceId)
        .optionalTree("details", details);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TransactionRequest
        && Arrays.equals(values(), ((TransactionRequest) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TransactionRequest").add("type", type).toString();
  }

  private Object[] values() {
    return new Object[] {type, amount, referenceId, installments, installmentType, details};
  }

  /** Builds a {@link TransactionRequest}. Each method checks its value at once. */
  public static final class Builder {

    private final TransactionType type;
    private final BigDecimal amount;
    private String referenceId;
    private int installments = 1;
    private InstallmentType installmentType = InstallmentType.SINGLE;
    private Map<String, Object> details;

    private Builder(TransactionType type, BigDecimal amount) {
      this.type = Check.required(type, "type");
      this.amount = ChargeAmount.check(Check.required(amount, "amount"), "amount");
    }

    /**
     * Names the charge so it can be read back and reversed. The terminal reads it raw from the
     * path, so it cannot hold spaces, accents, {@code /}, {@code ?}, {@code #} or {@code %}.
     *
     * @param id the reference
     * @return this builder
     */
    public Builder referenceId(String id) {
      referenceId = PathSegment.plain(id, "referenceId");
      return this;
    }

    public Builder installments(int count) {
      installments = Check.atLeastOne(count, "installments");
      return this;
    }

    public Builder installmentType(InstallmentType value) {
      installmentType = Check.required(value, "installmentType");
      return this;
    }

    /**
     * Extra data stored with the transaction.
     *
     * @param values text, numbers, booleans, null, lists and maps with text keys
     * @return this builder
     */
    public Builder details(Map<String, ?> values) {
      details = JsonDetails.from(Check.required(values, "details"), "details");
      return this;
    }

    public TransactionRequest build() {
      return new TransactionRequest(this);
    }
  }
}
