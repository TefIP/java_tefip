package br.com.tefip.sdk.testing;

public final class CardFixtures {

  public static final String REFERENCE_ID = "PDV-0091";
  public static final String PAID_CARD =
      Json.of(
          "{'id':'0193a5b4-0001','referenceId':'PDV-0091','type':'payment','status':'completed','description':'Mesa 12',"
              + "'amount':60,'createdAt':1763560000,'updatedAt':1763560100,"
              + "'lastAttempt':{'attemptId':'0193a5b4-00a1','outcome':'succeeded','message':null,'finishedAt':1763560100},"
              + "'result':{'charge':{'transactionReferenceId':'0193a5b4-00a1','chargedTotal':100,"
              + "'groupCardIds':['0193a5b4-0001','0193a5b4-0002'],'groupReferenceIds':['PDV-0091','PDV-0092'],"
              + "'nsu':'123','cAut':'456','tBand':'01','tPag':'03','acquirer':'Getnet','installments':1,"
              + "'installmentType':'single'}}}");
  public static final String PENDING_CARD =
      Json.of(
          "{'id':'0193a5b4-0003','referenceId':'Mesa 12/A','type':'print_text','status':'pending',"
              + "'createdAt':1763560000,'updatedAt':1763560000,'lastAttempt':null}");
  public static final String ANSWERED_CARD =
      Json.of(
          "{'id':'0193a5b4-0004','referenceId':'ASK-1','type':'ask_form','status':'completed','createdAt':1763560000,"
              + "'updatedAt':1763560100,'lastAttempt':{'attemptId':'a1','outcome':'succeeded','finishedAt':1763560100},"
              + "'result':{'answers':[{'id':1,'value':'2','displayValue':'Opção B'},{'id':2,'value':'Maria'}]}}");
  public static final String REVERSED_CARD =
      Json.of(
          "{'id':'0193a5b4-0005','referenceId':'EST-1','type':'reversal','status':'completed','createdAt':1763560000,"
              + "'updatedAt':1763560100,'lastAttempt':{'attemptId':'a2','outcome':'succeeded','finishedAt':1763560100},"
              + "'result':{'reversal':{'transactionReferenceId':'0193a5b4-00a1','alreadyReversed':false},"
              + "'resolvedExternally':false}}");
  public static final String CARD_WITH_UNKNOWN_STATUS =
      Json.of(
          "{'id':'x','referenceId':'PDV-0091','type':'payment','status':'archived','createdAt':1763560000,"
              + "'updatedAt':1763560000,'lastAttempt':null}");

  private CardFixtures() {}
}
