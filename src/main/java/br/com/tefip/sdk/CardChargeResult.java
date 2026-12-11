package br.com.tefip.sdk;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The charge that paid a payment card, maybe together with other cards of the queue. */
public final class CardChargeResult {

  private final String transactionReferenceId;
  private final BigDecimal chargedTotal;
  private final List<String> groupCardIds;
  private final List<String> groupReferenceIds;
  private final String nsu;
  private final String cAut;
  private final String tBand;
  private final String tPag;
  private final String acquirer;
  private final int installments;
  private final InstallmentType installmentType;

  private CardChargeResult(JsonFields json) {
    transactionReferenceId = json.text("transactionReferenceId");
    chargedTotal = json.number("chargedTotal");
    groupCardIds = json.texts("groupCardIds");
    groupReferenceIds = json.texts("groupReferenceIds");
    nsu = json.optionalText("nsu");
    cAut = json.optionalText("cAut");
    tBand = json.optionalText("tBand");
    tPag = json.optionalText("tPag");
    acquirer = json.optionalText("acquirer");
    installments = json.int32("installments");
    installmentType = json.choice("installmentType", InstallmentType::fromWire);
  }

  static CardChargeResult read(JsonFields json) {
    return new CardChargeResult(json);
  }

  /**
   * The reference id of the stored transaction, to read it back or reverse it.
   *
   * @return the reference id
   */
  public String getTransactionReferenceId() {
    return transactionReferenceId;
  }

  /**
   * The amount charged in one go for every card of the group.
   *
   * @return the total charged
   */
  public BigDecimal getChargedTotal() {
    return chargedTotal;
  }

  public List<String> getGroupCardIds() {
    return groupCardIds;
  }

  public List<String> getGroupReferenceIds() {
    return groupReferenceIds;
  }

  public Optional<String> getNsu() {
    return Optional.ofNullable(nsu);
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

  public Optional<String> getAcquirer() {
    return Optional.ofNullable(acquirer);
  }

  public int getInstallments() {
    return installments;
  }

  public InstallmentType getInstallmentType() {
    return installmentType;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof CardChargeResult
        && Arrays.equals(values(), ((CardChargeResult) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("CardChargeResult")
        .add("transactionReferenceId", transactionReferenceId)
        .add("chargedTotal", chargedTotal)
        .add("groupCardIds", groupCardIds)
        .add("groupReferenceIds", groupReferenceIds)
        .add("nsu", nsu)
        .add("cAut", cAut)
        .add("tBand", tBand)
        .add("tPag", tPag)
        .add("acquirer", acquirer)
        .add("installments", installments)
        .add("installmentType", installmentType)
        .toString();
  }

  private Object[] values() {
    return new Object[] {
      transactionReferenceId,
      chargedTotal,
      groupCardIds,
      groupReferenceIds,
      nsu,
      cAut,
      tBand,
      tPag,
      acquirer,
      installments,
      installmentType
    };
  }
}
