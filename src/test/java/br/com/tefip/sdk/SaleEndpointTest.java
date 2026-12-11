package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import br.com.tefip.sdk.testing.SaleFixtures;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SaleEndpointTest {

  @Test
  void opensASaleWithAnEmptyObjectWhenNoDataIsGiven() {
    FakeTransport transport = FakeTransport.replying(200, SaleFixtures.EMPTY_COUPON);

    SaleCoupon coupon = client(transport).sale().post();

    assertEquals("{}", transport.onlyBodyText());
    assertEquals(Optional.of("application/json"), transport.onlyRequest().getContentType());
    assertEquals(Arrays.asList("POST /sale"), transport.targets());
    assertTrue(coupon.getItems().isEmpty());
    assertEquals(0, BigDecimal.ZERO.compareTo(coupon.getSummary().getTotal()));
  }

  @Test
  void sendsTheSaleDataAndReadsTheWholeCoupon() {
    FakeTransport transport = FakeTransport.replying(200, SaleFixtures.COUPON);
    SaleData sale =
        SaleData.builder()
            .customerName("João da Silva")
            .additionalInfo("Mesa 12")
            .total(new BigDecimal("17.50"))
            .build();

    SaleCoupon coupon = client(transport).sale().post(sale);

    assertEquals(
        Json.of("{'customerName':'João da Silva','additionalInfo':'Mesa 12','total':17.50}"),
        transport.onlyBodyText());
    assertEquals(Optional.of("João da Silva"), coupon.getSale().getCustomerName());
    assertEquals(Optional.empty(), coupon.getSale().getSellerName());
    assertEquals(new BigDecimal("0.125"), coupon.getItems().get(1).getQuantity());
    assertTrue(coupon.getItems().get(1).isCanceled());
    assertEquals(Optional.of(new BigDecimal("0.5")), coupon.getItems().get(0).getAddition());
    assertEquals(SalePaymentType.PIX, coupon.getPayments().get(0).getType());
    assertEquals(Optional.of("Frete"), coupon.getAdditions().get(0).getAdditionalInfo());
    SaleSummary summary = coupon.getSummary();
    assertEquals(new BigDecimal("19.5"), summary.getSubtotal());
    assertEquals(new BigDecimal("5"), summary.getDiscount());
    assertEquals(new BigDecimal("1"), summary.getItemDiscount());
    assertEquals(new BigDecimal("0.5"), summary.getItemAddition());
    assertEquals(new BigDecimal("3"), summary.getSurcharge());
    assertEquals(new BigDecimal("17.5"), summary.getTotal());
  }

  @Test
  void getsPatchesAndClearsTheSale() {
    FakeTransport transport =
        FakeTransport.replying(200, SaleFixtures.COUPON)
            .thenReply(200, SaleFixtures.COUPON)
            .thenReply(200, SaleFixtures.EMPTY_COUPON);
    TefIPClient client = client(transport);

    client.sale().get();
    client.sale().patch(SaleData.builder().sellerName("Maria").build());
    client.sale().clear();

    assertEquals(
        Arrays.asList("GET /sale", "PATCH /sale", "DELETE /sale/clear"), transport.targets());
    assertEquals(Json.of("{'sellerName':'Maria'}"), transport.bodyText(1));
    assertEquals(Optional.empty(), transport.requests().get(2).getBody());
  }

  @Test
  void postsAnItemAndReadsItBack() {
    FakeTransport transport = FakeTransport.replying(200, SaleFixtures.ITEM);
    SaleItem item = newItem().discount(new BigDecimal("1.00")).additionalInfo("Cor azul").build();

    SaleItem saved = client(transport).saleItem().post(item);

    assertEquals(
        Json.of(
            "{'id':'ITEM-001','code':'7891000100103','description':'Produto Exemplo','quantity':2,"
                + "'unitPrice':10.00,'total':19.50,'discount':1.00,'additionalInfo':'Cor azul'}"),
        transport.onlyBodyText());
    assertEquals(Arrays.asList("POST /sale/item"), transport.targets());
    assertEquals(new BigDecimal("19.5"), saved.getTotal());
    assertFalse(saved.isCanceled());
  }

  @Test
  void sendsCanceledOnlyWhenTheItemIsCanceled() {
    FakeTransport transport = FakeTransport.replying(200, SaleFixtures.ITEM);

    client(transport).saleItem().patch("ITEM-001", newItem().canceled(true).build());

    assertTrue(transport.onlyBodyText().contains("\"canceled\":true"));
    assertEquals(Arrays.asList("PATCH /sale/item/ITEM-001"), transport.targets());
  }

  @Test
  void deletesCancelsAndClearsItemsAndReturnsTheCoupon() {
    FakeTransport transport =
        FakeTransport.replying(200, SaleFixtures.COUPON)
            .thenReply(200, SaleFixtures.COUPON)
            .thenReply(200, SaleFixtures.EMPTY_COUPON);
    TefIPClient client = client(transport);

    client.saleItem().delete("ITEM-001");
    client.saleItem().cancel("ITEM-002");
    SaleCoupon coupon = client.saleItem().clear();

    assertEquals(
        Arrays.asList(
            "DELETE /sale/item/ITEM-001",
            "POST /sale/item/ITEM-002/cancel",
            "DELETE /sale/item/clear"),
        transport.targets());
    assertTrue(coupon.getItems().isEmpty());
  }

  @Test
  void refusesTheIdClearOnEveryEntryCall() {
    FakeTransport transport = new FakeTransport();
    TefIPClient client = client(transport);
    SaleAdjustment clear = SaleAdjustment.builder("clear", BigDecimal.ONE).build();

    assertThrows(
        TefIPValidationException.class,
        () ->
            client
                .saleItem()
                .post(
                    SaleItem.builder(
                            "clear", "1", "x", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE)
                        .build()));
    assertThrows(TefIPValidationException.class, () -> client.saleItem().cancel("clear"));
    assertThrows(TefIPValidationException.class, () -> client.salePayment().delete("clear"));
    assertThrows(TefIPValidationException.class, () -> client.saleDiscount().patch("clear", clear));
    assertThrows(TefIPValidationException.class, () -> client.saleAddition().post(clear));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void postsAPaymentOfUnknownTypeByDefault() {
    FakeTransport transport = FakeTransport.replying(200, SaleFixtures.PAYMENT);

    SalePayment payment =
        client(transport)
            .salePayment()
            .post(SalePayment.builder("PGTO-001", new BigDecimal("20")).build());

    assertEquals(Json.of("{'id':'PGTO-001','tPag':'99','value':20}"), transport.onlyBodyText());
    assertEquals(SalePaymentType.UNKNOWN, payment.getType());
  }

  @Test
  void writesEveryFieldOfAPayment() {
    FakeTransport transport = FakeTransport.replying(200, SaleFixtures.PAYMENT);
    SalePayment payment =
        SalePayment.builder("PGTO-001", new BigDecimal("20.00"))
            .type(SalePaymentType.PIX)
            .description("Pix")
            .additionalInfo("Caixa 1")
            .build();

    client(transport).salePayment().patch("PGTO-001", payment);

    assertEquals(
        Json.of(
            "{'id':'PGTO-001','tPag':'17','description':'Pix','value':20.00,'additionalInfo':'Caixa 1'}"),
        transport.onlyBodyText());
    assertEquals(Arrays.asList("PATCH /sale/payment/PGTO-001"), transport.targets());
  }

  @Test
  void sendsDiscountsAndAdditionsToTheirOwnPaths() {
    FakeTransport transport =
        FakeTransport.replying(200, SaleFixtures.ADJUSTMENT)
            .thenReply(200, SaleFixtures.ADJUSTMENT)
            .thenReply(200, SaleFixtures.COUPON);
    TefIPClient client = client(transport);

    SaleAdjustment discount =
        client
            .saleDiscount()
            .post(
                SaleAdjustment.builder("DESC-001", new BigDecimal("5"))
                    .description("Fidelidade")
                    .build());
    client
        .saleAddition()
        .patch("ACRS-001", SaleAdjustment.builder("ACRS-001", new BigDecimal("3")).build());
    client.saleAddition().delete("ACRS-001");
    client.saleDiscount().clear();
    client.salePayment().clear();
    client.salePayment().delete("PGTO-001");
    client.saleDiscount().delete("DESC-001");

    assertEquals(Optional.of("Fidelidade"), discount.getDescription());
    assertEquals(
        Json.of("{'id':'DESC-001','description':'Fidelidade','value':5}"), transport.bodyText(0));
    assertEquals(
        Arrays.asList(
            "POST /sale/discount",
            "PATCH /sale/addition/ACRS-001",
            "DELETE /sale/addition/ACRS-001",
            "DELETE /sale/discount/clear",
            "DELETE /sale/payment/clear",
            "DELETE /sale/payment/PGTO-001",
            "DELETE /sale/discount/DESC-001"),
        transport.targets());
  }

  @Test
  void finalizesWithoutABodyWhenNoOptionsAreGiven() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    SuccessResponse response = client(transport).saleFinalize().post();

    assertEquals(Arrays.asList("POST /sale/finalize"), transport.targets());
    assertEquals(Optional.empty(), transport.onlyRequest().getBody());
    assertEquals("Operação realizada com sucesso", response.getMessage());
  }

  @Test
  void cancelsWithTheResultScreenOptions() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport)
        .saleCancel()
        .post(SaleClosingOptions.builder().showResultScreen(false).messageInterval(0).build());

    assertEquals(Arrays.asList("POST /sale/cancel"), transport.targets());
    assertEquals(
        Json.of("{'showResultScreen':false,'messageInterval':0}"), transport.onlyBodyText());
  }

  @Test
  void writesEveryClosingOption() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);
    SaleClosingOptions options =
        SaleClosingOptions.builder()
            .message("Obrigado")
            .showMessage(true)
            .showCloseButton(false)
            .showResultScreen(true)
            .buttonCloseText("Fechar")
            .messageInterval(3000)
            .build();

    client(transport).saleFinalize().post(options);

    assertEquals(
        Json.of(
            "{'message':'Obrigado','showMessage':true,'showCloseButton':false,'showResultScreen':true,"
                + "'buttonCloseText':'Fechar','messageInterval':3000}"),
        transport.onlyBodyText());
  }

  @Test
  void reportsAnActiveSaleAsAConflict() {
    FakeTransport transport = FakeTransport.replying(409, DeviceFixtures.CONFLICT_ERROR);

    TefIPRequestException exception =
        assertThrows(TefIPRequestException.class, () -> client(transport).sale().post());

    assertEquals(409, exception.getStatusCode());
    assertEquals("Já existe uma venda ativa!", exception.getMessage());
    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void comparesItemsByValue() {
    assertEquals(newItem().build(), newItem().build());
    assertEquals(newItem().build().hashCode(), newItem().build().hashCode());
    assertTrue(newItem().build().toString().contains("ITEM-001"));
  }

  @Test
  void refusesAnItemWithoutItsRequiredValues() {
    assertThrows(
        TefIPValidationException.class,
        () ->
            SaleItem.builder("ITEM-1", null, "x", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
    assertThrows(TefIPValidationException.class, () -> SalePayment.builder("P", null));
  }

  private static SaleItem.Builder newItem() {
    return SaleItem.builder(
        "ITEM-001",
        "7891000100103",
        "Produto Exemplo",
        new BigDecimal("2"),
        new BigDecimal("10.00"),
        new BigDecimal("19.50"));
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
