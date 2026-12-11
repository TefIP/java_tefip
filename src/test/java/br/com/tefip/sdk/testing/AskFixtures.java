package br.com.tefip.sdk.testing;

import br.com.tefip.sdk.AskOption;
import br.com.tefip.sdk.AskParameters;
import br.com.tefip.sdk.AskQuestion;
import br.com.tefip.sdk.QuestionType;
import java.util.Arrays;

public final class AskFixtures {

  public static final String ANSWER = Json.of("{'id':1,'value':'Joao da Silva'}");
  public static final String ANSWERS =
      Json.of("[{'id':1,'value':'Joao'},{'id':2,'value':'2','displayValue':'Opção B'}]");
  public static final String CANCELLED = Json.of("{'code':499,'message':'Pergunta cancelada'}");
  public static final String CANCEL_SUCCESS =
      Json.of("{'message':'Pergunta cancelada com sucesso'}");

  private AskFixtures() {}

  public static AskQuestion nameQuestion() {
    return AskQuestion.builder()
        .id(1)
        .question("Qual o seu nome?")
        .type(QuestionType.TEXT)
        .required(true)
        .build();
  }

  public static AskQuestion choiceQuestion() {
    return AskQuestion.builder()
        .id(2)
        .type(QuestionType.BUTTON)
        .options(Arrays.asList(AskOption.of(1, "Sim"), AskOption.of(2, "Não", "nao")))
        .build();
  }

  public static AskParameters allParameters() {
    return AskParameters.builder()
        .buttonText("Confirmar")
        .showCancelButton(true)
        .buttonCancelText("Voltar")
        .showSuccessMessage(true)
        .successMessage("Pronto")
        .successMessageInterval(2000)
        .confirmAnswer(false)
        .build();
  }

  public static AskQuestion fullQuestion() {
    return AskQuestion.builder()
        .id(3)
        .question("Documento")
        .type(QuestionType.CPF_OR_CNPJ)
        .required(false)
        .minLength(11)
        .maxLength(14)
        .defaultValue("123")
        .mask("###.###.###-##")
        .regex("^[0-9]+$")
        .errorMessage("Documento inválido")
        .build();
  }
}
