package br.com.tefip.sdk.testing.contract;

import br.com.tefip.sdk.AskFormRequest;
import br.com.tefip.sdk.AskRequest;
import br.com.tefip.sdk.CardPayment;
import br.com.tefip.sdk.CardPaymentType;
import br.com.tefip.sdk.CardRequest;
import br.com.tefip.sdk.CarouselTransition;
import br.com.tefip.sdk.DisplayCarouselRequest;
import br.com.tefip.sdk.DisplayImageRequest;
import br.com.tefip.sdk.DisplayTextRequest;
import br.com.tefip.sdk.InstallmentType;
import br.com.tefip.sdk.LogStream;
import br.com.tefip.sdk.MoneyCallOptions;
import br.com.tefip.sdk.NotificationRequest;
import br.com.tefip.sdk.SaleAdjustment;
import br.com.tefip.sdk.SaleClosingOptions;
import br.com.tefip.sdk.SaleData;
import br.com.tefip.sdk.SaleItem;
import br.com.tefip.sdk.SalePayment;
import br.com.tefip.sdk.SalePaymentType;
import br.com.tefip.sdk.TransactionRequest;
import br.com.tefip.sdk.TransactionType;
import br.com.tefip.sdk.testing.AskFixtures;
import br.com.tefip.sdk.testing.CardFixtures;
import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.LogFixtures;
import br.com.tefip.sdk.testing.PrintFixtures;
import br.com.tefip.sdk.testing.SaleFixtures;
import br.com.tefip.sdk.testing.TransactionFixtures;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public final class ContractCalls {

  private static final List<ContractCall> ALL = Collections.unmodifiableList(build());

  private ContractCalls() {}

  public static List<ContractCall> all() {
    return ALL;
  }

  public static ContractCall named(String name) {
    for (ContractCall call : ALL) {
      if (call.name().equals(name)) {
        return call;
      }
    }
    throw new IllegalArgumentException("no contract call named " + name);
  }

  public static List<CardRequest> everyOrder() {
    return Arrays.asList(
        CardRequest.payment(
                CardFixtures.REFERENCE_ID,
                CardPayment.builder(new BigDecimal("60.00"))
                    .paymentType(CardPaymentType.CREDIT)
                    .installments(3)
                    .installmentType(InstallmentType.SELLER)
                    .details(Collections.singletonMap("table", 12))
                    .build())
            .withDescription("Mesa 12"),
        CardRequest.payment("PAY-2", CardPayment.builder(new BigDecimal("10.5")).build()),
        CardRequest.reversalOfCard("REV-1", CardFixtures.REFERENCE_ID),
        CardRequest.reversalOfTransaction("REV-2", TransactionFixtures.REFERENCE_ID),
        CardRequest.printText("PRT-1", PrintFixtures.receipt()),
        CardRequest.printImage("PRT-2", PrintFixtures.PNG),
        CardRequest.printXml("PRT-3", "<nfeProc/>"),
        CardRequest.printAcbr("PRT-4", "</ce>Olá"),
        CardRequest.ask(
            "ASK-1", AskRequest.of(AskFixtures.choiceQuestion(), AskFixtures.allParameters())),
        CardRequest.askForm("ASK-2", fullForm()),
        CardRequest.notification("NOT-1", NotificationRequest.of("Pedido", "Mesa 12")),
        CardRequest.displayText("DSP-1", fullText()),
        CardRequest.displayImage(
            "DSP-2",
            DisplayImageRequest.builder("https://example.com/a.png")
                .showCloseButton(true)
                .build()));
  }

  private static List<ContractCall> build() {
    List<ContractCall> calls = new ArrayList<>();
    addTerminalCalls(calls);
    addTransactionCalls(calls);
    addScreenAndPrintCalls(calls);
    addSaleCalls(calls);
    addAskCalls(calls);
    addLogCalls(calls);
    addCardCalls(calls);
    return calls;
  }

  private static void addTerminalCalls(List<ContractCall> calls) {
    calls.add(call("status", json(DeviceFixtures.STATUS), client -> client.status().get()));
    calls.add(call("info", json(DeviceFixtures.INFO), client -> client.info().get()));
    calls.add(call("restart", json(DeviceFixtures.STATUS), client -> client.restart().post()));
    calls.add(
        call(
            "notification",
            json(DeviceFixtures.SUCCESS),
            client -> client.notification().post(NotificationRequest.of("Pedido", "Mesa 12"))));
  }

  private static void addTransactionCalls(List<ContractCall> calls) {
    MoneyCallOptions options =
        MoneyCallOptions.callerName(TransactionFixtures.CALLER_NAME)
            .withTimeout(Duration.ofMinutes(3));
    calls.add(
        call(
            "transaction getAll",
            json("[" + TransactionFixtures.RECORD + "]"),
            client -> client.transaction().getAll()));
    calls.add(
        call(
            "transaction post",
            json(TransactionFixtures.RESPONSE),
            client ->
                client
                    .transaction()
                    .post(
                        TransactionRequest.builder(TransactionType.PIX, new BigDecimal("10.50"))
                            .referenceId(TransactionFixtures.REFERENCE_ID)
                            .build(),
                        options)));
    calls.add(
        call(
            "transaction post with details",
            json(TransactionFixtures.RESPONSE),
            client ->
                client
                    .transaction()
                    .post(
                        TransactionRequest.builder(TransactionType.CREDIT, new BigDecimal("300.00"))
                            .referenceId("ORDER-2")
                            .installments(3)
                            .installmentType(InstallmentType.SELLER)
                            .details(Collections.singletonMap("table", 12))
                            .build())));
    calls.add(
        call(
            "transaction get",
            json(TransactionFixtures.RECORD),
            client -> client.transaction().get(TransactionFixtures.REFERENCE_ID)));
    calls.add(
        call(
            "reversal",
            json(TransactionFixtures.RESPONSE),
            client -> client.reversal().post(TransactionFixtures.REFERENCE_ID, options)));
  }

  private static void addScreenAndPrintCalls(List<ContractCall> calls) {
    calls.add(
        call(
            "print image",
            json(DeviceFixtures.SUCCESS),
            client -> client.printImage().post(PrintFixtures.PNG)));
    calls.add(
        call(
            "print text",
            json(DeviceFixtures.SUCCESS),
            client -> client.printText().post(PrintFixtures.receipt())));
    calls.add(
        call(
            "print xml",
            json(DeviceFixtures.SUCCESS),
            client -> client.printXml().post("<nfeProc/>")));
    calls.add(
        call(
            "print acbr",
            json(DeviceFixtures.SUCCESS),
            client -> client.printAcbr().post("</ce>Olá")));
    calls.add(
        call(
            "display image bytes",
            json(DeviceFixtures.SUCCESS),
            client -> client.displayImage().post(PrintFixtures.PNG, false)));
    calls.add(
        call(
            "display image source",
            json(DeviceFixtures.SUCCESS),
            client ->
                client
                    .displayImage()
                    .postSource(
                        DisplayImageRequest.builder("https://example.com/a.png")
                            .showCloseButton(true)
                            .build())));
    calls.add(
        call(
            "display text",
            json(DeviceFixtures.SUCCESS),
            client -> client.displayText().post(fullText())));
    calls.add(
        call(
            "display carousel",
            json(DeviceFixtures.SUCCESS),
            client ->
                client
                    .displayCarousel()
                    .post(
                        DisplayCarouselRequest.builder(
                                Collections.singletonList("https://example.com/a.png"))
                            .intervalMs(3000)
                            .transition(CarouselTransition.FADE)
                            .backgroundColor("white")
                            .showCloseButton(false)
                            .build())));
    calls.add(
        call(
            "display clear", json(DeviceFixtures.SUCCESS), client -> client.displayClear().post()));
    calls.add(
        call("display pop", json(DeviceFixtures.SUCCESS), client -> client.displayPop().post()));
  }

  private static void addSaleCalls(List<ContractCall> calls) {
    calls.add(call("sale get", json(SaleFixtures.COUPON), client -> client.sale().get()));
    calls.add(
        call("sale post empty", json(SaleFixtures.EMPTY_COUPON), client -> client.sale().post()));
    calls.add(
        call("sale post", json(SaleFixtures.COUPON), client -> client.sale().post(fullSale())));
    calls.add(
        call("sale patch", json(SaleFixtures.COUPON), client -> client.sale().patch(fullSale())));
    calls.add(call("sale clear", json(SaleFixtures.EMPTY_COUPON), client -> client.sale().clear()));
    calls.add(
        call(
            "sale item post",
            json(SaleFixtures.ITEM),
            client -> client.saleItem().post(fullItem())));
    calls.add(
        call(
            "sale item patch",
            json(SaleFixtures.ITEM),
            client -> client.saleItem().patch("ITEM-001", fullItem())));
    calls.add(
        call(
            "sale item delete",
            json(SaleFixtures.COUPON),
            client -> client.saleItem().delete("ITEM-001")));
    calls.add(
        call(
            "sale item cancel",
            json(SaleFixtures.COUPON),
            client -> client.saleItem().cancel("ITEM-001")));
    calls.add(
        call("sale item clear", json(SaleFixtures.COUPON), client -> client.saleItem().clear()));
    calls.add(
        call(
            "sale payment post",
            json(SaleFixtures.PAYMENT),
            client -> client.salePayment().post(fullPayment())));
    calls.add(
        call(
            "sale payment patch",
            json(SaleFixtures.PAYMENT),
            client -> client.salePayment().patch("PGTO-001", fullPayment())));
    calls.add(
        call(
            "sale payment delete",
            json(SaleFixtures.COUPON),
            client -> client.salePayment().delete("PGTO-001")));
    calls.add(
        call(
            "sale payment clear",
            json(SaleFixtures.COUPON),
            client -> client.salePayment().clear()));
    for (String kind : Arrays.asList("discount", "addition")) {
      addAdjustmentCalls(calls, kind);
    }
    calls.add(
        call(
            "sale finalize", json(DeviceFixtures.SUCCESS), client -> client.saleFinalize().post()));
    calls.add(
        call(
            "sale finalize with options",
            json(DeviceFixtures.SUCCESS),
            client -> client.saleFinalize().post(fullClosing())));
    calls.add(
        call(
            "sale cancel",
            json(DeviceFixtures.SUCCESS),
            client -> client.saleCancel().post(fullClosing())));
  }

  private static void addAdjustmentCalls(List<ContractCall> calls, String kind) {
    boolean discount = kind.equals("discount");
    calls.add(
        call(
            "sale " + kind + " post",
            json(SaleFixtures.ADJUSTMENT),
            client ->
                (discount ? client.saleDiscount() : client.saleAddition()).post(fullAdjustment())));
    calls.add(
        call(
            "sale " + kind + " patch",
            json(SaleFixtures.ADJUSTMENT),
            client ->
                (discount ? client.saleDiscount() : client.saleAddition())
                    .patch("AJ-001", fullAdjustment())));
    calls.add(
        call(
            "sale " + kind + " delete",
            json(SaleFixtures.COUPON),
            client -> (discount ? client.saleDiscount() : client.saleAddition()).delete("AJ-001")));
    calls.add(
        call(
            "sale " + kind + " clear",
            json(SaleFixtures.COUPON),
            client -> (discount ? client.saleDiscount() : client.saleAddition()).clear()));
  }

  private static void addAskCalls(List<ContractCall> calls) {
    calls.add(
        call(
            "ask",
            json(AskFixtures.ANSWER),
            client ->
                client
                    .ask()
                    .post(
                        AskRequest.of(AskFixtures.choiceQuestion(), AskFixtures.allParameters()))));
    calls.add(
        call("ask form", json(AskFixtures.ANSWERS), client -> client.askForm().post(fullForm())));
    calls.add(
        call("ask cancel", json(AskFixtures.CANCEL_SUCCESS), client -> client.askCancel().post()));
  }

  private static void addLogCalls(List<ContractCall> calls) {
    calls.add(
        call(
            "logs",
            json(LogFixtures.ENTRIES),
            client -> client.log().getAll(LogFixtures.filter(), "falha", true)));
    calls.add(
        call(
            "logs zip",
            transport -> transport.thenReplyBytes(200, new byte[] {0x50, 0x4B}),
            client -> client.log().downloadZip(LogFixtures.filter())));
    calls.add(
        call(
            "logs stream",
            transport ->
                transport.thenReplyStream(
                    200,
                    new ByteArrayInputStream(
                        (LogFixtures.FIRST_EVENT + "\n\n").getBytes(StandardCharsets.UTF_8))),
            client -> {
              try (LogStream stream = client.log().stream()) {
                stream.next();
              }
            }));
  }

  private static void addCardCalls(List<ContractCall> calls) {
    for (CardRequest order : everyOrder()) {
      calls.add(
          call(
              "card post " + order.getType() + " " + order.getReferenceId(),
              json(CardFixtures.PENDING_CARD),
              client -> client.card().post(order)));
    }
    calls.add(
        call("card get", json(CardFixtures.PAID_CARD), client -> client.card().get("Mesa 12/A")));
    calls.add(
        call(
            "card delete",
            json(CardFixtures.PENDING_CARD),
            client -> client.card().delete(CardFixtures.REFERENCE_ID)));
    calls.add(
        call(
            "card complete",
            json(CardFixtures.PENDING_CARD),
            client -> client.card().complete(CardFixtures.REFERENCE_ID)));
  }

  private static AskFormRequest fullForm() {
    return AskFormRequest.of(
        Arrays.asList(
            AskFixtures.nameQuestion(), AskFixtures.choiceQuestion(), AskFixtures.fullQuestion()),
        AskFixtures.allParameters());
  }

  private static DisplayTextRequest fullText() {
    return DisplayTextRequest.builder(PrintFixtures.receipt())
        .backgroundColor("#003366")
        .showCloseButton(true)
        .build();
  }

  private static SaleData fullSale() {
    return SaleData.builder()
        .customerDocument("12345678909")
        .customerName("Maria")
        .sellerName("João")
        .additionalInfo("Mesa 12")
        .total(new BigDecimal("15.50"))
        .build();
  }

  private static SaleItem fullItem() {
    return SaleItem.builder(
            "ITEM-001",
            "7891234567890",
            "Café",
            new BigDecimal("2"),
            new BigDecimal("5.50"),
            new BigDecimal("11.00"))
        .canceled(true)
        .discount(new BigDecimal("1.00"))
        .addition(new BigDecimal("0.50"))
        .additionalInfo("Sem açúcar")
        .build();
  }

  private static SalePayment fullPayment() {
    return SalePayment.builder("PGTO-001", new BigDecimal("15.50"))
        .type(SalePaymentType.PIX)
        .description("Pix")
        .additionalInfo("Caixa 1")
        .build();
  }

  private static SaleAdjustment fullAdjustment() {
    return SaleAdjustment.builder("AJ-001", new BigDecimal("1.50"))
        .description("Cupom")
        .additionalInfo("Promoção")
        .build();
  }

  private static SaleClosingOptions fullClosing() {
    return SaleClosingOptions.builder()
        .message("Obrigado")
        .showMessage(true)
        .showCloseButton(true)
        .showResultScreen(true)
        .buttonCloseText("Fechar")
        .messageInterval(3000)
        .build();
  }

  private static ContractCall call(
      String name, Consumer<FakeTransport> reply, ContractCall.Send send) {
    return new ContractCall(name, reply, send);
  }

  private static Consumer<FakeTransport> json(String body) {
    return transport -> transport.thenReply(200, body);
  }
}
