<a name="readme-top"></a>

<h1 align="center">JAVA_TEFIP</h1>

<br />

<p align="center">
  Java SDK for communicating with TEF IP terminals, enabling transactions, printing, and display management.
  <br />
  <a href="https://github.com/TefIP/java_tefip#how-to-use"><strong>Explore the docs</strong></a>
  <br />
  <br />
  <a href="https://github.com/TefIP/java_tefip/issues">Report Bug</a>
  ·
  <a href="https://github.com/TefIP/java_tefip/pulls">Request Feature</a>
</p>

<br>

<div align='center'>

[![Maven Central](https://img.shields.io/maven-central/v/br.com.tefip/tefip-sdk.svg?style=plastic)](https://central.sonatype.com/artifact/br.com.tefip/tefip-sdk)
[![Version](https://img.shields.io/github/v/release/TefIP/java_tefip?style=plastic)](https://github.com/TefIP/java_tefip/releases)
[![CI](https://img.shields.io/github/actions/workflow/status/TefIP/java_tefip/ci.yml?branch=main&label=CI&style=plastic)](https://github.com/TefIP/java_tefip/actions)
[![Java](https://img.shields.io/badge/Java-8%2B%20%7C%20Android%20API%2026%2B-orange?style=plastic)](https://adoptium.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

</div>

<br>

---

<details>
  <summary>Table of Contents</summary>
  <ol>
    <li><a href="#about-the-project">About The Project</a></li>
    <li><a href="#platform-support">Platform Support</a></li>
    <li><a href="#getting-started">Getting Started</a></li>
    <li><a href="#how-to-use">How to Use</a></li>
    <li><a href="#features">Features</a></li>
    <li><a href="#contributing">Contributing</a></li>
    <li><a href="#contact">Contact</a></li>
  </ol>
</details>

---

## About The Project

`tefip-sdk` is a Java SDK for interacting with [TEF IP](https://www.tefip.com.br) payment terminals. It provides a structured way to:

* Perform transactions (PIX, credit, debit, money, and food, meal and fuel vouchers) and reversals
* Query transaction status and terminal info
* Queue orders for the operator to run on the terminal
* Manage the sale screen: items, payments, discounts, additions, finalization, and cancellation
* Display text, images, and carousels on the terminal
* Print text, images, XML, or ACBr content
* Ask user input through terminal questions
* Read, download and stream logs, and send local notifications to the terminal

Every call is synchronous and the client is thread-safe. Requests and responses are immutable classes with enums for every fixed value, optional response fields come as `Optional`, money is `BigDecimal`, and the SDK never retries a request on its own. It has no runtime dependencies.

<i>This project is distributed under the MIT License. See `LICENSE` for more information.</i>

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Platform Support

| Java 8+ | Android API 26+ (8.0) | Kotlin (JVM and Android) |
|:-------:|:---------------------:|:------------------------:|
| ✅ tested on 8, 17 and 21 | ✅ checked against the API 26 signatures | ✅ plain Java API |

The jar is Java 8 bytecode and uses only APIs present in Java 8 and in Android API 26 (checked in the build with Animal Sniffer). The tests run on Java 8, 17 and 21, on Linux and Windows. On Android, calls block the thread: run them off the main thread (see [Using from Kotlin](#using-from-kotlin)), and declare the `INTERNET` permission. A terminal reached over plain `http` on Android 9+ needs a network security config that allows cleartext traffic to its address. The SDK follows that config for every call: a charge or reversal to an address where cleartext is not permitted fails before anything is sent.

The HTTP layer sits behind the `br.com.tefip.sdk.TefIPTransport` interface, so it can be replaced (for example in tests) without touching the rest of the SDK.

### Where your application runs

The terminal serves its API on the local network. An application on the same network (a PDV on the shop's computer) calls it directly, for example `http://127.0.0.1:9050` when the terminal runs on the same machine.

An application hosted in the cloud cannot reach a terminal inside the shop's network. Use the TEF IP command relay instead: enable **Comunicação remota** on the terminal and pass the relay address shown there as the base URL. The path is kept:

```java
TefIPClient tefip =
    TefIPClient.builder()
        .baseUrl("https://relay.example.com/t/terminal-code")
        .credentials("pdv", "senha-do-pdv")
        .build();
```

The relay does not carry `log().downloadZip`, `log().stream` or a `/card` `referenceId` that contains `/` (it answers 404, "Rota indisponível pela comunicação remota"). Use another order reference when the queue is reached through the relay.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Getting Started

Maven:

```xml
<dependency>
  <groupId>br.com.tefip</groupId>
  <artifactId>tefip-sdk</artifactId>
  <version>1.0.0</version>
</dependency>
```

Gradle (Kotlin DSL):

```kotlin
dependencies {
    implementation("br.com.tefip:tefip-sdk:1.0.0")
}
```

Gradle (Groovy DSL):

```groovy
dependencies {
    implementation 'br.com.tefip:tefip-sdk:1.0.0'
}
```

```java
import br.com.tefip.sdk.TefIPClient;
import br.com.tefip.sdk.TerminalStatus;
import java.time.Duration;

TefIPClient tefip =
    TefIPClient.builder()
        .baseUrl("http://127.0.0.1:9050")
        .credentials("pdv", "senha-do-pdv")
        .timeout(Duration.ofSeconds(10))
        .build();

TerminalStatus status = tefip.status().get();
```

| Builder option | Default | Notes |
|----------------|---------|-------|
| `baseUrl` | `http://127.0.0.1:9050` | `http` or `https`; a path is kept; credentials, query and fragment are refused |
| `credentials(username, password)` | none | Basic Auth, sent only when both are set |
| `timeout` | none | Applies to every call except charge, reversal and questions |
| `header(name, value)` | none | Extra header for every request |
| `transport` | `HttpURLConnection` | Any `br.com.tefip.sdk.TefIPTransport` |

One `TefIPClient` can be shared by the whole application: it holds no connection, and each call opens and closes its own.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## How to Use

Every endpoint group is a method of `TefIPClient` that returns an object with methods named after the HTTP verb: `tefip.transaction().post(...)`. Every call also has an overload with a `Duration timeout` as its last argument; charges and reversals take theirs inside `MoneyCallOptions`. A full flow is in [`example/src/main/java/br/com/tefip/example/Checkout.java`](example/src/main/java/br/com/tefip/example/Checkout.java).

### Money safety (read before charging)

* A charge (`transaction().post`) and a reversal (`reversal().post`) are sent **at most once**. They do not go through `HttpURLConnection`, which may reconnect and write a request again after a network error: the SDK writes them itself, in one piece, over a new connection with `Connection: close`, with no retry and no redirect followed. A request the caller stops waiting for before it is written is never written afterwards.
* They ignore the client `timeout` and wait as long as the terminal takes. Pass a timeout in `MoneyCallOptions` only if you really want to give up earlier, and know that giving up does not cancel the charge on the terminal. Interrupting the thread after the request was sent has the same effect.
* When the result is not known, the exception has `isOutcomeUnknown() == true`: network failure, timeout or interruption after sending, an incomplete or unreadable success response, a redirect (3xx), HTTP 408 and 5xx (a 503 from a proxy or relay included). A connection that could not be opened sent nothing, so its outcome is known. The only 503 treated as known is the terminal's own busy answer, `{"code":503,"message":...}` (`isTerminalBusy()`). **When the outcome is unknown, never charge again**: read `transaction().get(referenceId)` and check that the stored row has the amount and type you sent.
* A read-back is not always conclusive. The terminal saves a charge or a reversal only after the acquirer answers, so a charge that is not found yet, or a reversed charge that still reads as `PAID`, may still have gone through. When the read-back does not settle it, confirm on the terminal before trying again.
* Always send a new `referenceId` per charge and save it with the order, the amount and the type before charging, so a charge can be looked up after a restart and the terminal refuses a second charge with the same one. A charge sent without a `referenceId` cannot be read back: an unknown outcome must then be settled on the terminal.
* Amounts are BRL as `BigDecimal`, positive, below 100,000,000,000 (so the terminal keeps every cent exact) and with at most 2 decimals. Anything else is refused before sending; the SDK never rounds a value and writes the exact number to the JSON body.
* The password and the `Authorization` header never appear in exception messages or `toString()`. A `TransactionRequest` shows only its type. The terminal's own error text is kept in the exception (`getMessage()`, `getResponseBody()`): review it before writing it to a log.

### Error Handling

All exceptions are unchecked and extend `TefIPException`, which has `isOutcomeUnknown()`.

| Exception | When | Methods |
|-----------|------|---------|
| `TefIPValidationException` | The request was refused before sending (field and expected shape in the message) | none |
| `TefIPRequestException` | The terminal answered with an error, or could not be reached | `getStatusCode()` (`-1` when unreachable), `getResponseBody()`, `isTerminalBusy()` |
| `TefIPUnexpectedResponseException` | The answer could not be read (not JSON, missing field, wrong type, unknown enum value) | none |

```java
try {
  tefip.transaction().post(request);
} catch (TefIPException exception) {
  if (exception.isOutcomeUnknown()) {
    // do not charge again: check tefip.transaction().get(referenceId)
  } else if (exception instanceof TefIPRequestException) {
    TefIPRequestException refused = (TefIPRequestException) exception;
    System.out.println(refused.getStatusCode() + ": " + refused.getMessage());
  }
}
```

A `401` comes as plain text and the payment `403` has no `code`, so the HTTP status is always in `getStatusCode()`. A call made on an interrupted thread throws `TefIPRequestException` without sending anything, and keeps the interrupt flag.

### Using from Kotlin

The SDK is plain Java, so it works from Kotlin as it is. Calls block, so on Android or in coroutines run them on `Dispatchers.IO`:

```kotlin
val tefip = TefIPClient.builder()
    .baseUrl("http://127.0.0.1:9050")
    .credentials("pdv", "senha-do-pdv")
    .build()

suspend fun chargePix(referenceId: String): TransactionResponse = withContext(Dispatchers.IO) {
    tefip.transaction().post(
        TransactionRequest.builder(TransactionType.PIX, BigDecimal("15.00")).referenceId(referenceId).build(),
        MoneyCallOptions.callerName("Caixa 1").withTimeout(Duration.ofMinutes(3)),
    )
}
```

Cancelling the coroutine does not stop a call that is already running: `withContext` waits for it. Read the `Optional` getters with `.orElse(null)` to get a Kotlin nullable value.

### Transactions

```java
TransactionResponse response =
    tefip
        .transaction()
        .post(
            TransactionRequest.builder(TransactionType.CREDIT, new BigDecimal("150.90"))
                .referenceId("PEDIDO-1001")
                .installments(3)
                .installmentType(InstallmentType.SELLER)
                .build(),
            MoneyCallOptions.callerName("Caixa 1").withTimeout(Duration.ofMinutes(3)));

TransactionRecord transaction = tefip.transaction().get("PEDIDO-1001");
List<TransactionRecord> history = tefip.transaction().getAll();
tefip.reversal().post("PEDIDO-1001", MoneyCallOptions.callerName("Gerente"));
```

* `referenceId` must be non-empty, without spaces, accents, `/ ? # %`.
* `callerName` (sent as `X-Caller-Name`) is 1 to 64 characters of letters, digits, space, `.`, `_` and `-`.
* Dates (`getCreatedAt()`, `getUpdatedAt()`, `getCancelledAt()`) are `Instant`.
* `details(Map)` takes text, numbers, booleans, null, lists and maps with text keys; it comes back as an unmodifiable `Map` with numbers as `BigDecimal`.

### Order Queue (Card)

Orders wait on the terminal until the operator runs them. Their `referenceId` may hold any text up to 64 characters; the SDK percent-encodes it in the path.

```java
Card card =
    tefip
        .card()
        .post(
            CardRequest.payment("Mesa 12/A", CardPayment.builder(new BigDecimal("89.90")).build())
                .withDescription("Mesa 12"));
card = tefip.card().get("Mesa 12/A");
tefip.card().delete("Mesa 12/A");
tefip.card().complete("Mesa 12/A");
```

Factories: `payment`, `reversalOfCard`, `reversalOfTransaction`, `printText`, `printImage`, `printXml`, `printAcbr`, `ask`, `askForm`, `notification`, `displayText`, `displayImage`. A payment with an installment plan needs `paymentType`. Posting the same order again returns the stored card. Queuing a payment charges nothing, so `card()` calls follow the client `timeout`.

### Sale

```java
tefip.sale().post(SaleData.builder().customerName("Maria").build());
tefip
    .saleItem()
    .post(
        SaleItem.builder(
                "ITEM-1",
                "789",
                "Café",
                new BigDecimal("2"),
                new BigDecimal("7.50"),
                new BigDecimal("15.00"))
            .build());
tefip.saleDiscount().post(SaleAdjustment.builder("DESC-1", new BigDecimal("1.00")).build());
SaleCoupon coupon = tefip.sale().get();
tefip.saleFinalize().post(SaleClosingOptions.builder().message("Obrigado!").build());
```

`saleItem()`, `salePayment()`, `saleDiscount()` and `saleAddition()` have `post`, `patch`, `delete` and `clear`; `saleItem()` also has `cancel`. Adding or changing an entry returns the stored entry; removing returns the whole coupon. An entry id cannot be `clear`, because that path removes every entry.

### Printing and display

```java
tefip
    .printText()
    .post(
        Arrays.asList(
            TextLine.text(
                "TEF IP", TextStyle.builder().bold(true).alignment(TextAlignment.CENTER).build()),
            TextLine.columns(
                TextCell.of("Café").withSize(70),
                TextCell.of("R$ 15,00")
                    .withSize(30)
                    .withStyle(TextStyle.builder().alignment(TextAlignment.RIGHT).build())),
            TextLine.divider(),
            TextLine.qrCode("https://www.tefip.com.br")));
tefip.printImage().post(logoPng);
tefip.printXml().post(danfeXml);
tefip.printAcbr().post(acbrText);

tefip
    .displayText()
    .post(DisplayTextRequest.builder(Collections.singletonList(TextLine.text("Bem-vindo"))).build());
tefip.displayImage().post(bannerPng, false);
tefip
    .displayImage()
    .postSource(DisplayImageRequest.builder("https://example.com/banner.png").build());
tefip
    .displayCarousel()
    .post(
        DisplayCarouselRequest.builder(Collections.singletonList("https://example.com/1.png"))
            .intervalMs(3000)
            .build());
tefip.displayPop().post();
tefip.displayClear().post();
```

`TextLine` also builds `jump` (blank lines) and `table` (a header row and item rows). `printXml` sends the DANFE as `application/text` and `printAcbr` as `text/plain`, both in UTF-8.

### Ask

```java
Answer answer =
    tefip
        .ask()
        .post(
            AskRequest.of(
                AskQuestion.builder().question("CPF na nota?").type(QuestionType.CPF).build()));
System.out.println(answer.getDisplayValue());
```

Questions wait for the operator, so like charges they ignore the client `timeout`. `askForm()` asks several questions at once and returns one `Answer` per question; `askCancel()` closes the open question, and the waiting call ends with status 499.

### Terminal, logs and notifications

```java
TerminalStatus status = tefip.status().get();
TerminalInfo info = tefip.info().get();
tefip.restart().post();
tefip.notification().post(NotificationRequest.of("Pedido", "Novo pedido na mesa 12"));

List<LogEntry> logs =
    tefip
        .log()
        .getAll(LogFilter.builder().level(LogLevel.ERROR).limit(50).build(), "transaction", null);
byte[] zip =
    tefip
        .log()
        .downloadZip(LogFilter.builder().dateFrom(Instant.now().minus(Duration.ofDays(1))).build());

try (LogStream stream = tefip.log().stream(Duration.ofSeconds(10))) {
  while (stream.hasNext()) {
    System.out.println(stream.next().getMessage());
  }
}
```

The stream timeout covers only the start of the response; the stream itself runs until you stop reading and close it. `close()` may be called from another thread: it returns at once, and a `hasNext()` that is waiting returns `false` when the next line arrives (the terminal sends a heartbeat every 30 seconds). The terminal may deliver events in batches rather than one by one.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Features

| Area | Methods |
|------|---------|
| Transactions | `transaction().post`, `transaction().get`, `transaction().getAll`, `reversal().post` |
| Order queue | `card().post`, `card().get`, `card().delete`, `card().complete` |
| Sale | `sale()`, `saleItem()`, `salePayment()`, `saleDiscount()`, `saleAddition()`, `saleFinalize()`, `saleCancel()` |
| Questions | `ask()`, `askForm()`, `askCancel()` |
| Display | `displayImage()`, `displayText()`, `displayCarousel()`, `displayClear()`, `displayPop()` |
| Printing | `printImage()`, `printText()`, `printXml()`, `printAcbr()` |
| Logs | `log().getAll`, `log().downloadZip`, `log().stream` |
| Terminal | `status()`, `info()`, `restart()`, `notification()` |

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Contributing

Contributions are welcome. Fork the repo, create a branch, commit, and submit a pull request. Commit titles use [gitmoji](https://gitmoji.dev/) and versions follow [Semantic Versioning](https://semver.org/).

```bash
./mvnw spotless:check
./mvnw verify                      # build, tests, jars (sources and javadoc included)
./mvnw test -Dtest.jdk=8           # run the tests on another JDK registered in ~/.m2/toolchains.xml
scripts/sync-openapi.sh            # refresh the API spec from the sibling ../tefip repository
```

The end-to-end tests run only when `TEFIP_E2E_URL` points at a test terminal (with `TEFIP_E2E_USERNAME` and `TEFIP_E2E_PASSWORD`), and they refuse port 9050 unless `TEFIP_E2E_ALLOW_PORT_9050=1` says that the TEF IP there is an emulator. They use a new reference per run, so they can run again against the same terminal.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

## Contact

* GitHub: [TEF IP](https://github.com/TefIP)
* Website: https://www.djsystem.com.br

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---


## Maintained by

<p align="center">
  <a href="https://www.djsystem.com.br/">
    <img src="https://avatars.githubusercontent.com/u/85188542?s=200&v=4" />
    <p align="center">Built and maintained by DJSYSTEM.</p>
  </a>
</p>

<p align="right">(<a href="#readme-top">back to top</a>)</p>
