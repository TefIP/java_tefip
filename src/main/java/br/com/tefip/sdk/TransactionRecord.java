package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * A transaction stored on the terminal. {@link #toString()} leaves the payment and reversal details
 * out.
 */
public final class TransactionRecord {

  private final String referenceId;
  private final PaymentMethod type;
  private final TransactionStatus transactionStatus;
  private final InstallmentType installmentType;
  private final BigDecimal amount;
  private final int installments;
  private final String nsu;
  private final String cnpj;
  private final String cAut;
  private final String tBand;
  private final String tPag;
  private final String txid;
  private final String acquirer;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant cancelledAt;
  private final TransactionOrigin chargeOrigin;
  private final String chargeIdentification;
  private final TransactionOrigin reversalOrigin;
  private final String reversalIdentification;
  private final Map<String, Object> paymentDetails;
  private final Map<String, Object> reversalDetails;

  private TransactionRecord(JsonFields json) {
    referenceId = json.optionalText("referenceId");
    type = json.choice("type", PaymentMethod::fromWire);
    transactionStatus = json.choice("transactionStatus", TransactionStatus::fromWire);
    installmentType = json.choice("installmentType", InstallmentType::fromWire);
    amount = json.number("amount");
    installments = json.int32("installments");
    nsu = json.optionalText("nsu");
    cnpj = json.optionalText("cnpj");
    cAut = json.optionalText("cAut");
    tBand = json.optionalText("tBand");
    tPag = json.optionalText("tPag");
    txid = json.optionalText("txid");
    acquirer = json.optionalText("acquirer");
    createdAt = json.optionalUnixTime("createdAt");
    updatedAt = json.optionalUnixTime("updatedAt");
    cancelledAt = json.optionalUnixTime("cancelledAt");
    chargeOrigin = json.optionalChoice("chargeOrigin", TransactionOrigin::fromWire);
    chargeIdentification = json.optionalText("chargeIdentification");
    reversalOrigin = json.optionalChoice("reversalOrigin", TransactionOrigin::fromWire);
    reversalIdentification = json.optionalText("reversalIdentification");
    paymentDetails = json.optionalDetails("paymentDetails");
    reversalDetails = json.optionalDetails("reversalDetails");
  }

  static TransactionRecord read(JsonFields json) {
    return new TransactionRecord(json);
  }

  public Optional<String> getReferenceId() {
    return Optional.ofNullable(referenceId);
  }

  public PaymentMethod getType() {
    return type;
  }

  public TransactionStatus getTransactionStatus() {
    return transactionStatus;
  }

  public InstallmentType getInstallmentType() {
    return installmentType;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public int getInstallments() {
    return installments;
  }

  public Optional<String> getNsu() {
    return Optional.ofNullable(nsu);
  }

  public Optional<String> getCnpj() {
    return Optional.ofNullable(cnpj);
  }

  public Optional<String> getCAut() {
    return Optional.ofNullable(cAut);
  }

  public Optional<String> getTBand() {
    return Optional.ofNullable(tBand);
  }

  public Optional<String> getTPag() {
    return Optional.ofNullable(tPag);
  }

  public Optional<String> getTxid() {
    return Optional.ofNullable(txid);
  }

  public Optional<String> getAcquirer() {
    return Optional.ofNullable(acquirer);
  }

  public Optional<Instant> getCreatedAt() {
    return Optional.ofNullable(createdAt);
  }

  public Optional<Instant> getUpdatedAt() {
    return Optional.ofNullable(updatedAt);
  }

  public Optional<Instant> getCancelledAt() {
    return Optional.ofNullable(cancelledAt);
  }

  public Optional<TransactionOrigin> getChargeOrigin() {
    return Optional.ofNullable(chargeOrigin);
  }

  /**
   * The caller name sent with the charge.
   *
   * @return the name, empty when the charge had none
   */
  public Optional<String> getChargeIdentification() {
    return Optional.ofNullable(chargeIdentification);
  }

  public Optional<TransactionOrigin> getReversalOrigin() {
    return Optional.ofNullable(reversalOrigin);
  }

  public Optional<String> getReversalIdentification() {
    return Optional.ofNullable(reversalIdentification);
  }

  public Optional<Map<String, Object>> getPaymentDetails() {
    return Optional.ofNullable(paymentDetails);
  }

  public Optional<Map<String, Object>> getReversalDetails() {
    return Optional.ofNullable(reversalDetails);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TransactionRecord
        && Arrays.equals(values(), ((TransactionRecord) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TransactionRecord")
        .add("referenceId", referenceId)
        .add("type", type)
        .add("transactionStatus", transactionStatus)
        .add("installmentType", installmentType)
        .add("amount", amount)
        .add("installments", installments)
        .add("nsu", nsu)
        .add("cnpj", cnpj)
        .add("cAut", cAut)
        .add("tBand", tBand)
        .add("tPag", tPag)
        .add("txid", txid)
        .add("acquirer", acquirer)
        .add("createdAt", createdAt)
        .add("updatedAt", updatedAt)
        .add("cancelledAt", cancelledAt)
        .add("chargeOrigin", chargeOrigin)
        .add("chargeIdentification", chargeIdentification)
        .add("reversalOrigin", reversalOrigin)
        .add("reversalIdentification", reversalIdentification)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      referenceId,
      type,
      transactionStatus,
      installmentType,
      amount,
      installments,
      nsu,
      cnpj,
      cAut,
      tBand,
      tPag,
      txid,
      acquirer,
      createdAt,
      updatedAt,
      cancelledAt,
      chargeOrigin,
      chargeIdentification,
      reversalOrigin,
      reversalIdentification,
      paymentDetails,
      reversalDetails
    };
  }
}
