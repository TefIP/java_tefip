package br.com.tefip.sdk.testing.endtoend;

import br.com.tefip.sdk.CardPayment;
import br.com.tefip.sdk.CardRequest;
import br.com.tefip.sdk.InstallmentType;
import br.com.tefip.sdk.MoneyCallOptions;
import br.com.tefip.sdk.SaleAdjustment;
import br.com.tefip.sdk.SaleData;
import br.com.tefip.sdk.SaleItem;
import br.com.tefip.sdk.SalePayment;
import br.com.tefip.sdk.SalePaymentType;
import br.com.tefip.sdk.TextLine;
import br.com.tefip.sdk.TransactionRequest;
import br.com.tefip.sdk.TransactionType;
import java.math.BigDecimal;
import java.util.Collections;

public final class RealTerminalFixtures {

  public static final String RUN_ID = Long.toString(System.currentTimeMillis(), 36);
  public static final String CHARGE_REFERENCE_ID = "E2E-CHARGE-" + RUN_ID;
  public static final String CALLER_NAME = "Caixa 1";
  public static final String REVERSAL_CALLER_NAME = "Gerente";
  public static final String CARD_REFERENCE_ID =
      (RealTerminal.throughRelay() ? "Mesa 12-A-" : "Mesa 12/A-") + RUN_ID;
  public static final String PRINT_CARD_REFERENCE_ID = "E2E-PRINT-" + RUN_ID;
  public static final BigDecimal CHARGE_AMOUNT = new BigDecimal("12.34");

  private RealTerminalFixtures() {}

  public static TransactionRequest charge() {
    return TransactionRequest.builder(TransactionType.CREDIT, CHARGE_AMOUNT)
        .referenceId(CHARGE_REFERENCE_ID)
        .installments(1)
        .installmentType(InstallmentType.SINGLE)
        .build();
  }

  public static MoneyCallOptions chargeOptions() {
    return MoneyCallOptions.callerName(CALLER_NAME).withTimeout(RealTerminal.TIMEOUT);
  }

  public static MoneyCallOptions reversalOptions() {
    return MoneyCallOptions.callerName(REVERSAL_CALLER_NAME).withTimeout(RealTerminal.TIMEOUT);
  }

  public static TransactionRequest busyCharge() {
    return TransactionRequest.builder(TransactionType.PIX, new BigDecimal("1.00"))
        .referenceId("E2E-BUSY-" + RUN_ID)
        .build();
  }

  public static CardRequest paymentCard() {
    return CardRequest.payment(
            CARD_REFERENCE_ID, CardPayment.builder(new BigDecimal("150.90")).build())
        .withDescription("Mesa 12");
  }

  public static CardRequest printCard() {
    return CardRequest.printText(
        PRINT_CARD_REFERENCE_ID, Collections.singletonList(TextLine.text("Pedido 12")));
  }

  public static SaleData sale() {
    return SaleData.builder().customerName("João da Silva").additionalInfo("Mesa 12").build();
  }

  public static SaleItem item() {
    return SaleItem.builder(
            "ITEM-001",
            "7891000100103",
            "Café",
            new BigDecimal("2"),
            new BigDecimal("5.25"),
            new BigDecimal("10.50"))
        .build();
  }

  public static SalePayment payment() {
    return SalePayment.builder("PGTO-001", new BigDecimal("9.50"))
        .type(SalePaymentType.PIX)
        .build();
  }

  public static SaleAdjustment discount() {
    return SaleAdjustment.builder("DESC-001", new BigDecimal("1.00"))
        .description("Fidelidade")
        .build();
  }
}
