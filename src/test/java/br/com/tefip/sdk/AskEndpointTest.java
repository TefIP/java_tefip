package br.com.tefip.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.tefip.sdk.testing.AskFixtures;
import br.com.tefip.sdk.testing.DeviceFixtures;
import br.com.tefip.sdk.testing.FakeTransport;
import br.com.tefip.sdk.testing.Json;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AskEndpointTest {

  @Test
  void postsTheQuestionWithEmptyParametersAndReadsTheAnswer() {
    FakeTransport transport = FakeTransport.replying(200, AskFixtures.ANSWER);

    Answer answer = client(transport).ask().post(AskRequest.of(AskFixtures.nameQuestion()));

    assertEquals(
        Json.of(
            "{'parameters':{},'question':{'id':1,'question':'Qual o seu nome?','type':'TEXT','required':true}}"),
        transport.onlyBodyText());
    assertEquals(Arrays.asList("POST /ask"), transport.targets());
    assertEquals(1L, answer.getId());
    assertEquals("Joao da Silva", answer.getValue());
    assertEquals("Joao da Silva", answer.getDisplayValue());
  }

  @Test
  void postsEveryParameterAndOption() {
    FakeTransport transport = FakeTransport.replying(200, AskFixtures.ANSWER);

    client(transport)
        .ask()
        .post(AskRequest.of(AskFixtures.choiceQuestion(), AskFixtures.allParameters()));

    assertEquals(
        Json.of(
            "{'parameters':{'buttonText':'Confirmar','showCancelButton':true,'buttonCancelText':'Voltar',"
                + "'showSuccessMessage':true,'successMessage':'Pronto','successMessageInterval':2000,"
                + "'confirmAnswer':false},'question':{'id':2,'type':'BUTTON','options':[{'id':1,'name':'Sim'},"
                + "{'id':2,'name':'Não','value':'nao'}]}}"),
        transport.onlyBodyText());
  }

  @Test
  void writesEveryFieldOfAQuestion() {
    FakeTransport transport = FakeTransport.replying(200, AskFixtures.ANSWER);

    client(transport).ask().post(AskRequest.of(AskFixtures.fullQuestion()));

    assertEquals(
        Json.of(
            "{'parameters':{},'question':{'id':3,'question':'Documento','type':'CPFORCNPJ','required':false,"
                + "'minLength':11,'maxLength':14,'defaultValue':'123','mask':'###.###.###-##',"
                + "'regex':'^[0-9]+$','errorMessage':'Documento inválido'}}"),
        transport.onlyBodyText());
  }

  @Test
  void postsAFormAndReadsOneAnswerPerQuestion() {
    FakeTransport transport = FakeTransport.replying(200, AskFixtures.ANSWERS);
    AskFormRequest form =
        AskFormRequest.of(
            Arrays.asList(
                AskFixtures.nameQuestion(),
                AskQuestion.builder().id(2).type(QuestionType.CPF_OR_CNPJ).mask("###").build()));

    List<Answer> answers = client(transport).askForm().post(form);

    assertEquals(
        Json.of(
            "{'parameters':{},'questions':[{'id':1,'question':'Qual o seu nome?','type':'TEXT','required':true},"
                + "{'id':2,'type':'CPFORCNPJ','mask':'###'}]}"),
        transport.onlyBodyText());
    assertEquals(Arrays.asList("POST /ask/form"), transport.targets());
    assertEquals(2, answers.size());
    assertEquals("Opção B", answers.get(1).getDisplayValue());
  }

  @Test
  void waitsForTheOperatorBeyondTheClientTimeout() {
    FakeTransport transport =
        FakeTransport.replying(200, AskFixtures.ANSWER).thenReply(200, AskFixtures.ANSWERS);
    TefIPClient client =
        TefIPClient.builder().timeout(Duration.ofSeconds(1)).transport(transport).build();

    client.ask().post(AskRequest.of(AskFixtures.nameQuestion()));
    client.askForm().post(AskFormRequest.of(Collections.singletonList(AskFixtures.nameQuestion())));

    assertEquals(Optional.empty(), transport.requests().get(0).getTimeout());
    assertEquals(Optional.empty(), transport.requests().get(1).getTimeout());
  }

  @Test
  void usesTheTimeoutGivenToTheCall() {
    FakeTransport transport =
        FakeTransport.replying(200, AskFixtures.ANSWER).thenReply(200, AskFixtures.ANSWERS);
    TefIPClient client = client(transport);

    client.ask().post(AskRequest.of(AskFixtures.nameQuestion()), Duration.ofMinutes(2));
    client
        .askForm()
        .post(
            AskFormRequest.of(Collections.singletonList(AskFixtures.nameQuestion())),
            Duration.ofMinutes(3));

    assertEquals(Optional.of(Duration.ofMinutes(2)), transport.requests().get(0).getTimeout());
    assertEquals(Optional.of(Duration.ofMinutes(3)), transport.requests().get(1).getTimeout());
  }

  @Test
  void reportsACancelledQuestionAs499() {
    FakeTransport transport = FakeTransport.replying(499, AskFixtures.CANCELLED);

    TefIPRequestException exception =
        assertThrows(
            TefIPRequestException.class,
            () -> client(transport).ask().post(AskRequest.of(AskFixtures.nameQuestion())));

    assertEquals(499, exception.getStatusCode());
    assertEquals("Pergunta cancelada", exception.getMessage());
    assertFalse(exception.isOutcomeUnknown());
  }

  @Test
  void cancelsTheQuestionOnScreen() {
    FakeTransport transport = FakeTransport.replying(200, AskFixtures.CANCEL_SUCCESS);

    SuccessResponse response = client(transport).askCancel().post();

    assertEquals(Arrays.asList("POST /ask/cancel"), transport.targets());
    assertEquals(Optional.empty(), transport.onlyRequest().getBody());
    assertEquals("Pergunta cancelada com sucesso", response.getMessage());
  }

  @Test
  void refusesAFormWithoutQuestions() {
    assertThrows(
        TefIPValidationException.class,
        () -> AskFormRequest.of(Collections.<AskQuestion>emptyList()));
    assertThrows(
        TefIPValidationException.class,
        () -> AskFormRequest.of(Arrays.asList(AskFixtures.nameQuestion(), null)));
  }

  @Test
  void refusesAnOptionWithoutAName() {
    assertThrows(TefIPValidationException.class, () -> AskOption.of(1, null));
  }

  @Test
  void comparesAnswersByValue() {
    FakeTransport transport = FakeTransport.replying(200, AskFixtures.ANSWER);
    TefIPClient client = client(transport);

    Answer first = client.ask().post(AskRequest.of(AskFixtures.nameQuestion()));
    Answer second = client.ask().post(AskRequest.of(AskFixtures.nameQuestion()));

    assertEquals(first, second);
    assertTrue(first.toString().contains("Joao da Silva"));
  }

  private static TefIPClient client(FakeTransport transport) {
    return TefIPClient.builder().baseUrl(DeviceFixtures.BASE_URL).transport(transport).build();
  }
}
