package br.com.tefip.sdk;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * The result of a charge or a reversal the terminal confirmed. {@link #toString()} leaves the
 * acquirer details out.
 */
public final class TransactionResponse {

  private final String nsu;
  private final String cnpj;
  private final String cAut;
  private final String tBand;
  private final String tPag;
  private final String txid;
  private final String acquirer;
  private final Map<String, Object> details;

  private TransactionResponse(JsonFields json) {
    nsu = json.nullableText("nsu");
    cnpj = json.nullableText("cnpj");
    cAut = json.nullableText("cAut");
    tBand = json.nullableText("tBand");
    tPag = json.nullableText("tPag");
    txid = json.nullableText("txid");
    acquirer = json.nullableText("acquirer");
    details = json.nullableObject("details");
  }

  static TransactionResponse read(JsonFields json) {
    return new TransactionResponse(json);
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

  public Optional<Map<String, Object>> getDetails() {
    return Optional.ofNullable(details);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TransactionResponse
        && Arrays.equals(values(), ((TransactionResponse) other).values());
  }

  @Override
  public int hashCode() {
    return Arrays.hashCode(values());
  }

  @Override
  public String toString() {
    return ModelText.of("TransactionResponse")
        .add("nsu", nsu)
        .add("cnpj", cnpj)
        .add("cAut", cAut)
        .add("tBand", tBand)
        .add("tPag", tPag)
        .add("txid", txid)
        .add("acquirer", acquirer)
        .toString();
  }

  private Object[] values() {
    return new Object[] {nsu, cnpj, cAut, tBand, tPag, txid, acquirer, details};
  }
}
