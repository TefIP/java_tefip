package br.com.tefip.sdk.testing;

import br.com.tefip.sdk.QrCodeLevel;
import br.com.tefip.sdk.TextAlignment;
import br.com.tefip.sdk.TextCell;
import br.com.tefip.sdk.TextLine;
import br.com.tefip.sdk.TextStyle;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class PrintFixtures {

  public static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47};
  public static final String RECEIPT_JSON =
      Json.of(
          "[{'line':{'customization':{'font_style':{'bold':true,'italic':false},'font_name':'SF Mono',"
              + "'font_size':12,'alignment':2,'reverse':true},'content':'TEF IP'}},"
              + "{'line':{'content':'Cartão','sensive_content':'1234'}},{'line':{'divider':true}},"
              + "{'line':{'jump':2}},"
              + "{'line':{'column':[{'row':{'content':'PRODUTO','size':70}},"
              + "{'row':{'customization':{'alignment':2},'content':'R$ 5,50','size':30}}]}},"
              + "{'line':{'column':[{'header':[{'row':{'content':'A','size':50}},{'row':{'content':'B','size':50}}],"
              + "'items':[[{'row':{'content':'1'}},{'row':{'content':'2'}}]]}]}},"
              + "{'line':{'qrcode':{'size':150,'content':'https://www.tefip.com.br','level':'M'}}}]");

  private PrintFixtures() {}

  public static List<TextLine> receipt() {
    TextStyle bold =
        TextStyle.builder()
            .bold(true)
            .italic(false)
            .fontSize(12)
            .alignment(TextAlignment.RIGHT)
            .reverse(true)
            .fontName("SF Mono")
            .build();
    TextStyle right = TextStyle.builder().alignment(TextAlignment.RIGHT).build();
    return Arrays.asList(
        TextLine.text("TEF IP", bold),
        TextLine.text("Cartão", null, "1234"),
        TextLine.divider(),
        TextLine.jump(2),
        TextLine.columns(
            TextCell.of("PRODUTO").withSize(70),
            TextCell.of("R$ 5,50").withSize(30).withStyle(right)),
        TextLine.table(
            Arrays.asList(TextCell.of("A").withSize(50), TextCell.of("B").withSize(50)),
            Collections.singletonList(Arrays.asList(TextCell.of("1"), TextCell.of("2")))),
        TextLine.qrCode("https://www.tefip.com.br", 150, QrCodeLevel.MEDIUM));
  }
}
