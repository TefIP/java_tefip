package br.com.tefip.example;

import br.com.tefip.sdk.MoneyCallOptions;
import br.com.tefip.sdk.PaymentMethod;
import br.com.tefip.sdk.SaleClosingOptions;
import br.com.tefip.sdk.SaleData;
import br.com.tefip.sdk.SaleItem;
import br.com.tefip.sdk.SalePayment;
import br.com.tefip.sdk.SalePaymentType;
import br.com.tefip.sdk.TefIPClient;
import br.com.tefip.sdk.TefIPException;
import br.com.tefip.sdk.TefIPRequestException;
import br.com.tefip.sdk.TransactionRecord;
import br.com.tefip.sdk.TransactionRequest;
import br.com.tefip.sdk.TransactionResponse;
import br.com.tefip.sdk.TransactionStatus;
import br.com.tefip.sdk.TransactionType;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

/**
 * A checkout on the PDV: open the sale, add an item, charge it with Pix, register the payment and
 * finalize.
 */
public final class Checkout {

  private static final BigDecimal TOTAL = new BigDecimal("15.00");

  private enum ChargeResult {
    PAID,
    REFUSED,
    UNKNOWN
  }

  private Checkout() {}

  public static void main(String[] args) {
    TefIPClient tefip =
        TefIPClient.builder()
            .baseUrl("http://127.0.0.1:9050")
            .credentials("pdv", "senha-do-pdv")
            .timeout(Duration.ofSeconds(10))
            .build();
    // One new reference per charge attempt, so a read-back after an unknown outcome can only find
    // this charge. This example keeps it in memory: a real POS saves the reference, the amount and
    // the type with the order before charging, and settles a pending attempt after a restart
    // before creating a new one.
    String referenceId = "PEDIDO-" + UUID.randomUUID();

    tefip.sale().post(SaleData.builder().customerName("Maria").build());
    tefip
        .saleItem()
        .post(
            SaleItem.builder(
                    "ITEM-1",
                    "7891000100103",
                    "Café",
                    new BigDecimal("2"),
                    new BigDecimal("7.50"),
                    TOTAL)
                .build());

    ChargeResult charge = charge(tefip, referenceId);
    if (charge == ChargeResult.UNKNOWN) {
      // Neither cancel the sale nor charge again: the operator checks the terminal first.
      System.out.println(
          "Resultado desconhecido. Confira a transação "
              + referenceId
              + " no terminal antes de continuar.");
      return;
    }
    if (charge == ChargeResult.REFUSED) {
      tefip
          .saleCancel()
          .post(SaleClosingOptions.builder().message("Pagamento não aprovado").build());
      return;
    }

    tefip
        .salePayment()
        .post(
            SalePayment.builder("PGTO-1", TOTAL)
                .type(SalePaymentType.PIX)
                .description("Pix")
                .build());
    tefip
        .saleFinalize()
        .post(SaleClosingOptions.builder().message("Obrigado!").messageInterval(3000).build());
    System.out.println("Venda finalizada: " + referenceId);
  }

  private static ChargeResult charge(TefIPClient tefip, String referenceId) {
    TransactionRequest request =
        TransactionRequest.builder(TransactionType.PIX, TOTAL).referenceId(referenceId).build();
    MoneyCallOptions options =
        MoneyCallOptions.callerName("Caixa 1").withTimeout(Duration.ofMinutes(3));
    try {
      TransactionResponse approval = tefip.transaction().post(request, options);
      System.out.println("Aprovado, NSU " + approval.getNsu().orElse("-"));
      return ChargeResult.PAID;
    } catch (TefIPException exception) {
      if (exception.isOutcomeUnknown()) {
        // The charge may have run: read what the terminal stored instead of charging again.
        return readBack(tefip, referenceId);
      }
      if (exception instanceof TefIPRequestException) {
        TefIPRequestException refused = (TefIPRequestException) exception;
        System.out.println(
            "Cobrança recusada (" + refused.getStatusCode() + "): " + refused.getMessage());
        return ChargeResult.REFUSED;
      }
      throw exception;
    }
  }

  private static ChargeResult readBack(TefIPClient tefip, String referenceId) {
    try {
      TransactionRecord stored = tefip.transaction().get(referenceId);
      boolean sameCharge =
          stored.getAmount().compareTo(TOTAL) == 0 && stored.getType() == PaymentMethod.PIX;
      if (!sameCharge) {
        return ChargeResult.UNKNOWN;
      }
      if (stored.getTransactionStatus() == TransactionStatus.PAID) {
        return ChargeResult.PAID;
      }
      if (stored.getTransactionStatus() == TransactionStatus.CANCELLED) {
        return ChargeResult.REFUSED;
      }
      return ChargeResult.UNKNOWN;
    } catch (TefIPException exception) {
      // Not found is not proof: the terminal saves the charge after the acquirer approves it.
      return ChargeResult.UNKNOWN;
    }
  }
}
