package br.com.tefip.sdk.testing;

public final class TransactionFixtures {

  public static final String CALLER_NAME = "Caixa 1";
  public static final String REFERENCE_ID = "PDV-1";
  public static final String RESPONSE =
      Json.of(
          "{'nsu':'123456','cnpj':'12345678000199','cAut':null,'txid':'abc','tBand':null,'tPag':'17',"
              + "'details':null,'acquirer':'stone'}");
  public static final String RESPONSE_WITH_DETAILS =
      Json.of(
          "{'nsu':'000123','cnpj':null,'cAut':'A1B2','txid':null,'tBand':'01','tPag':'03',"
              + "'details':{'authorizationCode':'A1B2','installments':3},'acquirer':'emulator'}");
  public static final String RECORD =
      Json.of(
          "{'referenceId':'PDV-1','type':'pix','transactionStatus':'paid','installmentType':'single',"
              + "'amount':10.50,'installments':1,'nsu':'123456','cnpj':'12345678000199','cAut':null,"
              + "'tBand':null,'tPag':'17','txid':'abc','acquirer':'stone','createdAt':1767323045,"
              + "'updatedAt':1767323046,'cancelledAt':null,'chargeOrigin':'api',"
              + "'chargeIdentification':'Caixa 1','reversalOrigin':null,'reversalIdentification':null,"
              + "'paymentDetails':'{\\'table\\':12}','reversalDetails':'null'}");
  public static final String REVERSED_RECORD =
      Json.of(
          "{'referenceId':null,'type':'credit','transactionStatus':'cancelled','installmentType':'seller',"
              + "'amount':300.00,'installments':3,'nsu':null,'cnpj':null,'cAut':null,'tBand':null,"
              + "'tPag':null,'txid':null,'acquirer':null,'createdAt':1767323045,'updatedAt':1767323100,"
              + "'cancelledAt':1767323100,'chargeOrigin':'terminal','reversalOrigin':'api',"
              + "'reversalIdentification':'Gerente','paymentDetails':{'x':1}}");

  private TransactionFixtures() {}
}
