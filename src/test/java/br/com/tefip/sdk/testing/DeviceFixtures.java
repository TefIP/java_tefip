package br.com.tefip.sdk.testing;

public final class DeviceFixtures {

  public static final String USERNAME = "user";
  public static final String PASSWORD = "secret-çã";
  public static final String BASIC_AUTH = "Basic dXNlcjpzZWNyZXQtw6fDow==";
  public static final String BASE_URL = "http://127.0.0.1:51234";
  public static final String STATUS =
      Json.of("{'status':'ok','uptimeSeconds':42,'startedAt':'2026-01-02T03:04:05.000Z'}");
  public static final String INFO =
      Json.of(
          "{'appName':'TEF IP','version':'1.9.0','build':'31','platform':'android','locale':'pt_BR',"
              + "'timeZone':'America/Sao_Paulo','mode':'release','isActive':true,'isBusy':false}");
  public static final String SUCCESS = Json.of("{'message':'Operação realizada com sucesso'}");
  public static final String BUSY_ERROR =
      Json.of(
          "{'code':503,'message':'Aplicativo ocupado realizando outra operação, tente mais tarde!'}");
  public static final String CONFLICT_ERROR =
      Json.of("{'code':409,'message':'Já existe uma venda ativa!'}");
  public static final String PAYMENT_ERROR = Json.of("{'message':'Transação negada'}");

  private DeviceFixtures() {}
}
