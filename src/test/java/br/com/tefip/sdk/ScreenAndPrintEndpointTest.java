package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import br.com.tefip.sdk.testing.PrintFixtures;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ScreenAndPrintEndpointTest {

  @Test
  void sendsTheImageBytesToTheScreen() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport).displayImage().post(PrintFixtures.PNG);

    assertEquals(Arrays.asList("POST /display/image"), transport.targets());
    assertEquals(Optional.of("application/octet-stream"), transport.onlyRequest().getContentType());
    assertArrayEquals(PrintFixtures.PNG, transport.onlyRequest().getBody().get());
  }

  @Test
  void hidesTheCloseButtonThroughTheQuery() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport).displayImage().post(PrintFixtures.PNG, false);

    assertEquals(Arrays.asList("POST /display/image?showCloseButton=false"), transport.targets());
  }

  @Test
  void sendsAnImageSourceAsJson() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport)
        .displayImage()
        .postSource(
            DisplayImageRequest.builder("https://example.com/promo.png")
                .showCloseButton(false)
                .build());

    assertEquals(
        Json.of("{'image':'https://example.com/promo.png','showCloseButton':false}"),
        transport.onlyBodyText());
    assertEquals(Optional.of("application/json"), transport.onlyRequest().getContentType());
  }

  @Test
  void refusesAnEmptyImageWithoutSending() {
    FakeTransport transport = new FakeTransport();
    TefIPClient client = client(transport);

    assertThrows(TefIPValidationException.class, () -> client.displayImage().post(new byte[0]));
    assertThrows(TefIPValidationException.class, () -> client.printImage().post(new byte[0]));
    assertThrows(TefIPValidationException.class, () -> DisplayImageRequest.builder(""));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void showsTextLinesWithTheScreenOptions() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);
    TextStyle title =
        TextStyle.builder().bold(true).fontSize(24).alignment(TextAlignment.CENTER).build();
    DisplayTextRequest text =
        DisplayTextRequest.builder(Collections.singletonList(TextLine.text("CAIXA LIVRE", title)))
            .backgroundColor("#003366")
            .showCloseButton(true)
            .build();

    client(transport).displayText().post(text);

    assertEquals(Arrays.asList("POST /display/text"), transport.targets());
    assertEquals(
        Json.of(
            "{'content':[{'line':{'customization':{'font_style':{'bold':true},'font_size':24,'alignment':1},"
                + "'content':'CAIXA LIVRE'}}],'backgroundColor':'#003366','showCloseButton':true}"),
        transport.onlyBodyText());
  }

  @Test
  void showsACarousel() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);
    DisplayCarouselRequest carousel =
        DisplayCarouselRequest.builder(Arrays.asList("https://example.com/a.png", "iVBORw0KGgo="))
            .intervalMs(3000)
            .transition(CarouselTransition.SLIDE)
            .backgroundColor("white")
            .showCloseButton(false)
            .build();

    client(transport).displayCarousel().post(carousel);

    assertEquals(Arrays.asList("POST /display/carousel"), transport.targets());
    assertEquals(
        Json.of(
            "{'images':['https://example.com/a.png','iVBORw0KGgo='],'intervalMs':3000,'transition':'slide',"
                + "'backgroundColor':'white','showCloseButton':false}"),
        transport.onlyBodyText());
  }

  @Test
  void refusesACarouselWithoutImages() {
    assertThrows(
        TefIPValidationException.class,
        () -> DisplayCarouselRequest.builder(Collections.<String>emptyList()));
  }

  @Test
  void clearsAndPopsTheScreenWithoutABody() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);
    TefIPClient client = client(transport);

    client.displayClear().post();
    client.displayPop().post();

    assertEquals(Arrays.asList("POST /display/clear", "POST /display/pop"), transport.targets());
    assertEquals(Optional.empty(), transport.requests().get(0).getBody());
    assertEquals(Optional.empty(), transport.requests().get(1).getBody());
  }

  @Test
  void printsEveryKindOfLine() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport).printText().post(PrintFixtures.receipt());

    assertEquals(Arrays.asList("POST /print/text"), transport.targets());
    assertEquals(PrintFixtures.RECEIPT_JSON, transport.onlyBodyText());
  }

  @Test
  void refusesLinesThatCannotBePrinted() {
    assertThrows(TefIPValidationException.class, () -> TextLine.jump(0));
    assertThrows(TefIPValidationException.class, TextLine::columns);
    assertThrows(
        TefIPValidationException.class,
        () ->
            TextLine.table(
                Collections.<TextCell>emptyList(),
                Collections.singletonList(Arrays.asList(TextCell.of("1")))));
    assertThrows(TefIPValidationException.class, () -> TextLine.text(null));
    assertThrows(TefIPValidationException.class, () -> TextCell.of(null));
  }

  @Test
  void refusesAnEmptyReceiptWithoutSending() {
    FakeTransport transport = new FakeTransport();

    assertThrows(
        TefIPValidationException.class,
        () -> client(transport).printText().post(Collections.<TextLine>emptyList()));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void printsImageBytes() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport).printImage().post(PrintFixtures.PNG);

    assertEquals(Arrays.asList("POST /print/image"), transport.targets());
    assertEquals(Optional.of("application/octet-stream"), transport.onlyRequest().getContentType());
  }

  @Test
  void printsTheXmlAsUtf8TextWithItsContentType() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);
    String xml = "<nfeProc>ção</nfeProc>";

    client(transport).printXml().post(xml);

    assertEquals(Arrays.asList("POST /print/xml"), transport.targets());
    assertEquals(Optional.of("application/text"), transport.onlyRequest().getContentType());
    assertArrayEquals(
        xml.getBytes(StandardCharsets.UTF_8), transport.onlyRequest().getBody().get());
  }

  @Test
  void printsTheAcbrDocumentAsUtf8TextWithItsContentType() {
    FakeTransport transport = FakeTransport.replying(200, DeviceFixtures.SUCCESS);

    client(transport).printAcbr().post("</ce>Olá");

    assertEquals(Arrays.asList("POST /print/acbr"), transport.targets());
    assertEquals(Optional.of("text/plain"), transport.onlyRequest().getContentType());
    assertEquals("</ce>Olá", transport.onlyBodyText());
  }

  @Test
  void refusesAnEmptyDocumentWithoutSending() {
    FakeTransport transport = new FakeTransport();

    assertThrows(TefIPValidationException.class, () -> client(transport).printXml().post(""));
    assertThrows(TefIPValidationException.class, () -> client(transport).printAcbr().post(null));
    assertTrue(transport.requests().isEmpty());
  }

  @Test
  void describesALineByItsKind() {
    assertEquals("TextLine{kind=divider}", TextLine.divider().toString());
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
