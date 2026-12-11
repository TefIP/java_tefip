package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.AskFixtures;
import br.com.tefip.sdk.testing.CardFixtures;
import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class CardEndpointTest {

  static Stream<Arguments> ordersAndPayloads() {
    return Stream.of(
        Arguments.of(
            CardRequest.reversalOfCard("R-1", "PDV-0091"),
            "{'referenceId':'R-1','type':'reversal','payload':{'cardReferenceId':'PDV-0091'}}"),
        Arguments.of(
            CardRequest.reversalOfTransaction("R-1", "venda-1"),
            "{'referenceId':'R-1','type':'reversal','payload':{'transactionReferenceId':'venda-1'}}"),
        Arguments.of(
            CardRequest.printText("R-1", Collections.singletonList(TextLine.text("Olá"))),
            "{'referenceId':'R-1','type':'print_text','payload':{'content':[{'line':{'content':'Olá'}}]}}"),
        Arguments.of(
            CardRequest.printImage("R-1", new byte[] {1, 2, 3}),
            "{'referenceId':'R-1','type':'print_image','payload':{'image':'AQID'}}"),
        Arguments.of(
            CardRequest.printXml("R-1", "<nfeProc/>"),
            "{'referenceId':'R-1','type':'print_xml','payload':{'xml':'<nfeProc/>'}}"),
        Arguments.of(
            CardRequest.printAcbr("R-1", "</ce>Olá"),
            "{'referenceId':'R-1','type':'print_acbr','payload':{'content':'</ce>Olá'}}"),
        Arguments.of(
            CardRequest.ask("R-1", AskRequest.of(AskFixtures.nameQuestion())),
            "{'referenceId':'R-1','type':'ask','payload':{'parameters':{},'question':{'id':1,"
                + "'question':'Qual o seu nome?','type':'TEXT','required':true}}}"),
        Arguments.of(
            CardRequest.askForm(
                "R-1",
                AskFormRequest.of(
                    Collections.singletonList(AskFixtures.nameQuestion()),
                    AskParameters.builder().buttonText("OK").build())),
            "{'referenceId':'R-1','type':'ask_form','payload':{'parameters':{'buttonText':'OK'},"
                + "'questions':[{'id':1,'question':'Qual o seu nome?','type':'TEXT','required':true}]}}"),
        Arguments.of(
            CardRequest.notification("R-1", NotificationRequest.of("Pedido", "Mesa 12")),
            "{'referenceId':'R-1','type':'notification','payload':{'title':'Pedido','message':'Mesa 12'}}"),
        Arguments.of(
            CardRequest.displayText(
                "R-1",
                DisplayTextRequest.builder(Collections.singletonList(TextLine.text("Olá")))
                    .showCloseButton(false)
                    .build()),
            "{'referenceId':'R-1','type':'display_text','payload':{'content':[{'line':{'content':'Olá'}}],"
                + "'showCloseButton':false}}"),
        Arguments.of(
            CardRequest.displayImage(
                "R-1",
                DisplayImageRequest.builder("https://example.com/a.png")
                    .showCloseButton(true)
                    .build()),
            "{'referenceId':'R-1','type':'display_image','payload':{'image':'https://example.com/a.png',"
                + "'showCloseButton':true}}"));
  }

  @Test
  void postsAPaymentOrderAndReadsTheCharge() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.PAID_CARD);
    CardRequest request =
        CardRequest.payment(
                CardFixtures.REFERENCE_ID,
                CardPayment.builder(new BigDecimal("60.00"))
                    .paymentType(CardPaymentType.CREDIT)
                    .installments(3)
                    .installmentType(InstallmentType.SELLER)
                    .build())
            .withDescription("Mesa 12");

    Card card = client(transport).card().post(request);

    assertEquals(
        Json.of(
            "{'referenceId':'PDV-0091','type':'payment','description':'Mesa 12','payload':{'amount':60.00,"
                + "'tPag':'03','installments':3,'installmentType':'seller'}}"),
        transport.onlyBodyText());
    assertEquals(Arrays.asList("POST /card"), transport.targets());
    assertEquals("0193a5b4-0001", card.getId());
    assertEquals(CardFixtures.REFERENCE_ID, card.getReferenceId());
    assertEquals(CardStatus.COMPLETED, card.getStatus());
    assertEquals(CardType.PAYMENT, card.getType());
    assertEquals(Optional.of(new BigDecimal("60")), card.getAmount());
    assertEquals(Optional.of("Mesa 12"), card.getDescription());
    assertEquals(Instant.ofEpochSecond(1763560000), card.getCreatedAt());
    assertEquals(Instant.ofEpochSecond(1763560100), card.getUpdatedAt());
    CardLastAttempt attempt = card.getLastAttempt().get();
    assertEquals("0193a5b4-00a1", attempt.getAttemptId());
    assertEquals(CardAttemptOutcome.SUCCEEDED, attempt.getOutcome());
    assertEquals(Optional.empty(), attempt.getMessage());
    assertEquals(Optional.of(Instant.ofEpochSecond(1763560100)), attempt.getFinishedAt());
    CardChargeResult charge = card.getResult().get().getCharge().get();
    assertEquals("0193a5b4-00a1", charge.getTransactionReferenceId());
    assertEquals(new BigDecimal("100"), charge.getChargedTotal());
    assertEquals(Arrays.asList("0193a5b4-0001", "0193a5b4-0002"), charge.getGroupCardIds());
    assertEquals(Arrays.asList("PDV-0091", "PDV-0092"), charge.getGroupReferenceIds());
    assertEquals(Optional.of("123"), charge.getNsu());
    assertEquals(Optional.of("456"), charge.getCAut());
    assertEquals(Optional.of("01"), charge.getTBand());
    assertEquals(Optional.of("03"), charge.getTPag());
    assertEquals(Optional.of("Getnet"), charge.getAcquirer());
    assertEquals(1, charge.getInstallments());
    assertEquals(InstallmentType.SINGLE, charge.getInstallmentType());
  }

  @Test
  void leavesOutThePaymentTypeSoTheOperatorChoosesIt() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.PAID_CARD);
    CardPayment payment =
        CardPayment.builder(new BigDecimal("10.5"))
            .details(Collections.singletonMap("table", 12))
            .build();

    client(transport).card().post(CardRequest.payment("PDV-1", payment));

    assertEquals(
        Json.of(
            "{'referenceId':'PDV-1','type':'payment','payload':{'amount':10.5,'installments':1,"
                + "'installmentType':'single','details':{'table':12}}}"),
        transport.onlyBodyText());
  }

  @ParameterizedTest
  @MethodSource("ordersAndPayloads")
  void postsEachOrderTypeWithItsPayload(CardRequest order, String expected) {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.PENDING_CARD);

    client(transport).card().post(order);

    assertEquals(Json.of(expected), transport.onlyBodyText());
  }

  @Test
  void refusesAnInstallmentPlanWithoutPaymentType() {
    CardPayment.Builder builder =
        CardPayment.builder(BigDecimal.TEN).installments(3).installmentType(InstallmentType.BUYER);

    TefIPValidationException exception =
        assertThrows(TefIPValidationException.class, builder::build);

    assertEquals("paymentType is required with installmentType buyer", exception.getMessage());
  }

  @Test
  void refusesAPaymentAmountWithMoreThanTwoDecimals() {
    TefIPValidationException exception =
        assertThrows(
            TefIPValidationException.class, () -> CardPayment.builder(new BigDecimal("10.001")));

    assertTrue(exception.getMessage().startsWith("payload.amount must be"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", ".", ".."})
  void refusesAReferenceIdThatCannotBeAddressed(String referenceId) {
    assertThrows(
        TefIPValidationException.class, () -> CardRequest.printXml(referenceId, "<nfeProc/>"));
  }

  @Test
  void refusesAReferenceIdLongerThanSixtyFourCharacters() {
    assertThrows(
        TefIPValidationException.class, () -> CardRequest.printXml(repeat(65), "<nfeProc/>"));
  }

  @Test
  void refusesADescriptionLongerThanEightyCharacters() {
    CardRequest request = CardRequest.printXml("R-1", "<nfeProc/>");

    assertThrows(TefIPValidationException.class, () -> request.withDescription(repeat(81)));
  }

  @Test
  void refusesEmptyPayloads() {
    assertThrows(TefIPValidationException.class, () -> CardRequest.printImage("R-1", new byte[0]));
    assertThrows(TefIPValidationException.class, () -> CardRequest.printXml("R-1", ""));
    assertThrows(TefIPValidationException.class, () -> CardRequest.reversalOfCard("R-1", ""));
    assertThrows(TefIPValidationException.class, () -> CardRequest.ask("R-1", null));
  }

  @Test
  void keepsThePrintLinesItWasBuiltWith() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.PENDING_CARD);
    List<TextLine> lines = new ArrayList<>(Collections.singletonList(TextLine.text("Olá")));
    CardRequest request = CardRequest.printText("R-1", lines);

    lines.set(0, TextLine.text("Outro"));
    client(transport).card().post(request);

    assertEquals(
        Json.of(
            "{'referenceId':'R-1','type':'print_text','payload':{'content':[{'line':{'content':'Olá'}}]}}"),
        transport.onlyBodyText());
  }

  @Test
  void keepsThePayloadOutOfToString() {
    CardRequest request =
        CardRequest.payment("PDV-1", CardPayment.builder(new BigDecimal("123.45")).build())
            .withDescription("Mesa 12");

    assertEquals("CardRequest{type=PAYMENT}", request.toString());
  }

  @Test
  void percentEncodesTheReferenceIdOnGetDeleteAndComplete() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.PENDING_CARD);
    TefIPClient client = client(transport);

    Card card = client.card().get("Mesa 12/A");
    client.card().delete("Balcão#1");
    client.card().complete("100%");

    assertEquals(
        Arrays.asList(
            "GET /card/Mesa%2012%2FA",
            "DELETE /card/Balc%C3%A3o%231", "POST /card/100%25/complete"),
        transport.targets());
    assertEquals(Optional.empty(), card.getLastAttempt());
    assertEquals(Optional.empty(), card.getResult());
    assertEquals(Optional.empty(), card.getDescription());
    assertEquals(Optional.empty(), card.getAmount());
  }

  @ParameterizedTest
  @ValueSource(strings = {".", "..", ""})
  void refusesADotSegmentReferenceIdWithoutSending(String referenceId) {
    FakeTransport transport = new FakeTransport();

    assertThrows(TefIPValidationException.class, () -> client(transport).card().get(referenceId));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void readsTheAnswersOfAnAskOrder() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.ANSWERED_CARD);

    CardResult result = client(transport).card().get("ASK-1").getResult().get();

    assertEquals(2, result.getAnswers().get().size());
    assertEquals("Opção B", result.getAnswers().get().get(0).getDisplayValue());
    assertEquals("Maria", result.getAnswers().get().get(1).getDisplayValue());
  }

  @Test
  void readsTheReversalOfAReversalOrder() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.REVERSED_CARD);

    CardResult result = client(transport).card().get("EST-1").getResult().get();

    CardReversalResult reversal = result.getReversal().get();
    assertEquals("0193a5b4-00a1", reversal.getTransactionReferenceId());
    assertFalse(reversal.isAlreadyReversed());
    assertEquals(Optional.of(false), result.getResolvedExternally());
    assertEquals(Optional.empty(), result.getCharge());
  }

  @Test
  void refusesAStatusTheSdkDoesNotKnow() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.CARD_WITH_UNKNOWN_STATUS);

    TefIPUnexpectedResponseException exception =
        assertThrows(
            TefIPUnexpectedResponseException.class, () -> client(transport).card().get("PDV-0091"));

    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void keepsAServerErrorOfAPaymentOrderKnownBecauseQueuingChargesNothing() {
    FakeTransport transport = FakeTransport.replying(500, "boom");

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () ->
                client(transport)
                    .card()
                    .post(
                        CardRequest.payment("PDV-1", CardPayment.builder(BigDecimal.ONE).build())));

    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void usesTheClientTimeoutBecauseQueuingWaitsForNobody() {
    FakeTransport transport = FakeTransport.replying(200, CardFixtures.PAID_CARD);
    TefIPClient client =
        TefIPClient.builder().timeout(Duration.ofSeconds(7)).transport(transport).build();

    client.card().post(CardRequest.payment("PDV-1", CardPayment.builder(BigDecimal.ONE).build()));

    assertEquals(Optional.of(Duration.ofSeconds(7)), transport.onlyRequest().getTimeout());
  }

  private static String repeat(int count) {
    StringBuilder text = new StringBuilder();
    for (int index = 0; index < count; index++) {
      text.append('a');
    }
    return text.toString();
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
