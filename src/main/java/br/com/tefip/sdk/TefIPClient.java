package br.com.tefip.sdk;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The client of one TEF IP terminal. It is immutable and thread-safe; every call blocks until the
 * terminal answers. Create it with {@link #builder()}.
 */
public final class TefIPClient {

  private static final String DEFAULT_BASE_URL = "http://127.0.0.1:9050";

  private final Requester requester;
  private final TransactionEndpoint transaction;
  private final ReversalEndpoint reversal;
  private final StatusEndpoint status;
  private final InfoEndpoint info;
  private final RestartEndpoint restart;
  private final NotificationEndpoint notification;
  private final SaleEndpoint sale;
  private final SaleItemEndpoint saleItem;
  private final SalePaymentEndpoint salePayment;
  private final SaleAdjustmentEndpoint saleDiscount;
  private final SaleAdjustmentEndpoint saleAddition;
  private final SaleClosingEndpoint saleFinalize;
  private final SaleClosingEndpoint saleCancel;
  private final CardEndpoint card;
  private final LogEndpoint log;
  private final AskEndpoint ask;
  private final AskFormEndpoint askForm;
  private final CommandEndpoint askCancel;
  private final DisplayImageEndpoint displayImage;
  private final DisplayTextEndpoint displayText;
  private final DisplayCarouselEndpoint displayCarousel;
  private final CommandEndpoint displayClear;
  private final CommandEndpoint displayPop;
  private final PrintImageEndpoint printImage;
  private final PrintTextEndpoint printText;
  private final PrintDocumentEndpoint printXml;
  private final PrintDocumentEndpoint printAcbr;

  private TefIPClient(Requester requester) {
    this.requester = requester;
    transaction = new TransactionEndpoint(requester);
    reversal = new ReversalEndpoint(requester);
    status = new StatusEndpoint(requester);
    info = new InfoEndpoint(requester);
    restart = new RestartEndpoint(requester);
    notification = new NotificationEndpoint(requester);
    sale = new SaleEndpoint(requester);
    saleItem = new SaleItemEndpoint(requester);
    salePayment = new SalePaymentEndpoint(requester);
    saleDiscount = new SaleAdjustmentEndpoint(requester, "/sale/discount");
    saleAddition = new SaleAdjustmentEndpoint(requester, "/sale/addition");
    saleFinalize = new SaleClosingEndpoint(requester, "/sale/finalize");
    saleCancel = new SaleClosingEndpoint(requester, "/sale/cancel");
    card = new CardEndpoint(requester);
    log = new LogEndpoint(requester);
    ask = new AskEndpoint(requester);
    askForm = new AskFormEndpoint(requester);
    askCancel = new CommandEndpoint(requester, "/ask/cancel");
    displayImage = new DisplayImageEndpoint(requester);
    displayText = new DisplayTextEndpoint(requester);
    displayCarousel = new DisplayCarouselEndpoint(requester);
    displayClear = new CommandEndpoint(requester, "/display/clear");
    displayPop = new CommandEndpoint(requester, "/display/pop");
    printImage = new PrintImageEndpoint(requester);
    printText = new PrintTextEndpoint(requester);
    printXml = new PrintDocumentEndpoint(requester, "/print/xml", "application/text");
    printAcbr = new PrintDocumentEndpoint(requester, "/print/acbr", "text/plain");
  }

  public static Builder builder() {
    return new Builder();
  }

  public TransactionEndpoint transaction() {
    return transaction;
  }

  public ReversalEndpoint reversal() {
    return reversal;
  }

  public StatusEndpoint status() {
    return status;
  }

  public InfoEndpoint info() {
    return info;
  }

  public RestartEndpoint restart() {
    return restart;
  }

  public NotificationEndpoint notification() {
    return notification;
  }

  public LogEndpoint log() {
    return log;
  }

  public CardEndpoint card() {
    return card;
  }

  public SaleEndpoint sale() {
    return sale;
  }

  public SaleItemEndpoint saleItem() {
    return saleItem;
  }

  public SalePaymentEndpoint salePayment() {
    return salePayment;
  }

  public SaleAdjustmentEndpoint saleDiscount() {
    return saleDiscount;
  }

  public SaleAdjustmentEndpoint saleAddition() {
    return saleAddition;
  }

  public SaleClosingEndpoint saleFinalize() {
    return saleFinalize;
  }

  public SaleClosingEndpoint saleCancel() {
    return saleCancel;
  }

  public AskEndpoint ask() {
    return ask;
  }

  public AskFormEndpoint askForm() {
    return askForm;
  }

  public CommandEndpoint askCancel() {
    return askCancel;
  }

  public DisplayImageEndpoint displayImage() {
    return displayImage;
  }

  public DisplayTextEndpoint displayText() {
    return displayText;
  }

  public DisplayCarouselEndpoint displayCarousel() {
    return displayCarousel;
  }

  public CommandEndpoint displayClear() {
    return displayClear;
  }

  public CommandEndpoint displayPop() {
    return displayPop;
  }

  public PrintImageEndpoint printImage() {
    return printImage;
  }

  public PrintTextEndpoint printText() {
    return printText;
  }

  public PrintDocumentEndpoint printXml() {
    return printXml;
  }

  public PrintDocumentEndpoint printAcbr() {
    return printAcbr;
  }

  @Override
  public String toString() {
    return "TefIPClient{baseUrl=" + requester.baseUrl() + "}";
  }

  /** Builds a {@link TefIPClient}. Each method checks its value at once. */
  public static final class Builder {

    private String baseUrl = DEFAULT_BASE_URL;
    private String username;
    private String password;
    private Duration timeout;
    private final Map<String, String> headers = new LinkedHashMap<>();
    private TefIPTransport transport;

    private Builder() {}

    /**
     * The address of the terminal, {@code http://127.0.0.1:9050} by default. A path is kept, so a
     * relay address works.
     *
     * @param url an http or https URL with a host and no credentials, query or fragment
     * @return this builder
     */
    public Builder baseUrl(String url) {
      baseUrl = BaseUrl.normalize(url);
      return this;
    }

    /**
     * The Basic Auth credentials of the terminal. They are sent only when both are set.
     *
     * @param user the username, without {@code :}
     * @param secret the password
     * @return this builder
     */
    public Builder credentials(String user, String secret) {
      username = user;
      password = secret;
      return this;
    }

    /**
     * Limits each call except charges, reversals and questions, which wait for a person. A timeout
     * given to a call replaces it.
     *
     * @param limit from 1 millisecond to {@link Integer#MAX_VALUE} milliseconds
     * @return this builder
     */
    public Builder timeout(Duration limit) {
      timeout = TimeLimit.check(limit, "timeout");
      return this;
    }

    /**
     * Adds a header to every request.
     *
     * @param name an HTTP token that the SDK does not set itself
     * @param value printable ASCII
     * @return this builder
     */
    public Builder header(String name, String value) {
      headers.put(name, value);
      return this;
    }

    /**
     * Replaces how requests are sent; {@code HttpURLConnection} by default, with charges, reversals
     * and PATCH over the SDK's own HTTP/1.1 exchange.
     *
     * @param value the transport, which must keep the promises of {@link TefIPTransport}
     * @return this builder
     */
    public Builder transport(TefIPTransport value) {
      transport = Check.required(value, "transport");
      return this;
    }

    public TefIPClient build() {
      Map<String, String> requestHeaders = RequestHeaders.build(username, password, headers);
      TefIPTransport chosen = transport == null ? new HttpUrlConnectionTransport() : transport;
      return new TefIPClient(new Requester(baseUrl, requestHeaders, timeout, chosen));
    }
  }
}
