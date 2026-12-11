# java_tefip

Java SDK (`br.com.tefip:tefip-sdk` on Maven Central) for communicating with TEF IP payment terminals over HTTP.

## Code style
- Methods: 4-20 lines. Split if longer.
- Files: under 500 lines. Split by responsibility.
- One thing per method, one responsibility per type (SRP).
- Names: specific and unique. Avoid `Data`, `Handler`, `Manager`.
- Types: explicit. No raw types, no `Object` where a type exists. JSON is read through `JsonFields` and written with
  `JsonWriter` (both package-private), never through reflection.
- Fixed values are enums with a package-private `wire()` and `fromWire` (`Wire.find`). Models are final immutable
  classes with getters, `equals`, `hashCode` and `toString` (`ModelText`); requests with many optional fields have a
  builder; a field set that depends on the kind uses factories (`CardRequest`, `TextLine`).
- No public method returns `null`: optional response fields are `Optional`.
- No code duplication. Extract shared logic into a package-private type or method.
- Early returns over nested ifs. Max 2 levels of indentation.
- Exception messages name the field and the expected shape, never the received value.
- `-Xlint:all -Werror` (`-options` off: JDK 21 warns about source 8), google-java-format through Spotless, javadoc
  built with `-Xdoclint:all,-missing` and warnings as errors.
- Java 8 bytecode (`release` 8), Java 8 and Android API 26 APIs only: Animal Sniffer fails the build otherwise. No
  `java.net.http`, no `String.repeat`, no `List.of`.
- The machine may run another default charset and locale: always pass `StandardCharsets.UTF_8` and `Locale.ROOT`.

## Comments
- No narrative comments in code. Name things instead. Javadoc only where the type does not say enough (units,
  defaults, money behavior).

## Tests
- TDD: Red, Green, Refactor. No production code without a failing test first; a bug fix starts with a regression test.
- Every public member gets a test. Test names are English sentences in camelCase (`sendsTheChargeOnce`).
- JUnit 5, no Mockito. Fakes and fixtures never live inside a test file: they are in
  `src/test/java/br/com/tefip/sdk/testing/` (`FakeTransport`, `LocalServer`, `*Fixtures`).
- External I/O is faked through `FakeTransport` (an implementation of `TefIPTransport`); the default transport is
  tested against `LocalServer` (`com.sun.net.httpserver.HttpServer` on a free `127.0.0.1` port).
- Tests run on JDK 8, 17 and 21 through Maven toolchains (`-Dtest.jdk=8|17|21`).
- Tests must be F.I.R.S.T: fast, independent, repeatable, self-validating, timely.

## Dependencies
- Production: none. Never add a runtime dependency.
- Test only: JUnit 5, SnakeYAML and networknt `json-schema-validator` (contract test).
- Inject dependencies through the builder. HTTP goes through `TefIPTransport`.

## Structure
```
src/main/java/br/com/tefip/sdk/   # one package; public API plus package-private internals
  TefIPClient                     # builder; one accessor per endpoint group
  *Endpoint                       # one class per endpoint family
  Requester, Call, StatusError    # request pipeline (package-private)
  JsonParser, JsonWriter, JsonFields, JsonDetails, ChargeAmount, PathSegment, CallerName, TimeLimit...
  TefIPTransport, TransportRequest, TransportResponse        # public transport contract
  HttpUrlConnectionTransport, UrlConnectionExchange, SocketExchange, ChunkedBodyStream, Exchange
src/test/java/br/com/tefip/sdk/   # unit tests; contract test (ContractTest); end-to-end (endtoend/)
  testing/                        # fakes, fixtures, local server, contract/ and endtoend/ helpers
src/test/resources/contract/      # openapi.bundle.yaml, copied from ../tefip
example/                          # standalone Maven module: checkout with sale, Pix charge, unknown outcome
scripts/sync-openapi.sh           # copies the spec from ../tefip
```

## Logging
- The SDK does not log. Never put the password, the `Authorization` header or charge data in an exception message,
  `toString()` or anything a caller may log. The message of a foreign exception is not copied: only its class name.

## Project Overview

- **Artifact**: `br.com.tefip:tefip-sdk`, package `br.com.tefip.sdk`, `Automatic-Module-Name: br.com.tefip.sdk`,
  Java 8+, Android API 26+, MIT, DJSYSTEM.
- **Server**: the TEF IP app, sibling repo `../tefip`. Its contract is `specs/openapi.bundle.yaml`, copied to
  `src/test/resources/contract/openapi.bundle.yaml` by `scripts/sync-openapi.sh`. When the spec and the server code
  disagree, the server code (`lib/src/api/`) wins.
- **Version**: `<version>` in `pom.xml` (and `tefip-sdk.version` in `example/pom.xml`).

## Commands

```bash
./mvnw spotless:apply                      # format
./mvnw spotless:check
./mvnw test                                # on the JDK that runs Maven
./mvnw test -Dtest.jdk=8                   # on JDK 8 (17, 21) from ~/.m2/toolchains.xml
./mvnw test -Dtest=ContractTest
./mvnw verify                              # tests, signatures, main, sources and javadoc jars
./mvnw install -DskipTests && ./mvnw -f example/pom.xml verify
scripts/sync-openapi.sh [path-to-tefip]
```

Compile with JDK 11 or later (`release` 8); CI compiles with JDK 21.

## Architecture

`TefIPClient` builds one `Requester` (base URL, headers, client timeout, transport) and hands it to every endpoint.
An endpoint builds a `Call` (method, path, query, headers, body, content type and a `Call.Kind`: `QUERY`,
`MOVES_MONEY` or `WAITS_FOR_PERSON`) and asks the requester for `json`, `parsed`, `bytes` or `stream`.

- Status 2xx is success. Anything else becomes `TefIPRequestException` through `StatusError`.
- Response JSON is read through `JsonFields`; a missing field, a wrong type or an unknown enum value becomes
  `TefIPUnexpectedResponseException`.
- A transport failure becomes `TefIPRequestException` with status `-1`. A call on an interrupted thread is not sent.
- The default transport runs each exchange on a daemon worker thread and waits for it with the total deadline of
  `TransportRequest.getTimeout()`; on a timeout or an interrupt it aborts in the background. `Exchange` has three
  stages (preparing, cancelled, sending) under one lock: a caller that stops waiting before the send cancels it, the
  worker then never writes, and the failure is `RequestNotSentException` (outcome known). Everything goes through
  `HttpURLConnection` except charge, reversal (`TransportRequest.isMoneyCall()`) and PATCH (which it refuses): those
  use `SocketExchange`, a minimal HTTP/1.1 client over `Socket`/`SSLSocket` with `Connection: close`, one write, a
  4 MiB body cap, and an `IOException` for a truncated body, a bad status line, conflicting lengths or an unknown
  transfer coding. A `disconnect()` cannot interrupt a read in progress (the read holds the stream's monitor), so
  `LogStream.close()` from another thread takes effect at the next line (heartbeat every 30 s).

## Money rules (do not weaken)

- Charge (`POST /transaction`) and reversal (`POST /transaction/{referenceId}/reversal`) are `MOVES_MONEY`: sent once
  over `SocketExchange`, no retry, no redirect, no connection reuse (`Connection: close`). `HttpURLConnection` is not
  used for them because it reconnects and writes the request head again after a write error, and for a reversal
  (0-byte body) the head is the whole request. Every other request with a body still uses
  `setFixedLengthStreamingMode`: without it `HttpURLConnection` resends a POST after an `IOException`
  (`HttpTransportTest.sendsAQueueOrderOnlyOnceWhenTheConnectionDropsAfterTheBody`).
- `isOutcomeUnknown() == true` only for those two calls, on transport failure, timeout or interruption after sending,
  unreadable 2xx or 2xx without the transaction, HTTP 408 and 5xx. The only known 503 is the terminal's busy body
  `{"code":503,"message":...}` with an integer `code`; a proxy or relay 503 is unknown.
- Charge, reversal, ask and askForm ignore the client timeout; only a timeout passed in the call applies (read
  timeout 0 without one).
- Amounts: positive BRL `BigDecimal`, at most 2 decimals, below 100000000000, refused before sending, never rounded
  (`ChargeAmount`), written as the exact JSON number (`toPlainString`).
- `/transaction` `referenceId` is a plain path segment (no space, accent, `/ ? # %`); `/card` `referenceId` is
  percent-encoded (not empty, `.` or `..`). `callerName` (`X-Caller-Name`) is 1-64 of `A-Za-z0-9 ._-`. A sale entry
  id cannot be `clear`.

## Endpoints

| Accessor | Methods | Route |
|----------|---------|-------|
| `transaction()` | `post`, `get`, `getAll` | `/transaction` |
| `reversal()` | `post` | `/transaction/{referenceId}/reversal` |
| `card()` | `post`, `get`, `delete`, `complete` | `/card` |
| `sale()` | `get`, `post`, `patch`, `clear` | `/sale` |
| `saleItem()` | `post`, `patch`, `delete`, `cancel`, `clear` | `/sale/item` |
| `salePayment()`, `saleDiscount()`, `saleAddition()` | `post`, `patch`, `delete`, `clear` | `/sale/payment`, `/sale/discount`, `/sale/addition` |
| `saleFinalize()`, `saleCancel()` | `post` | `/sale/finalize`, `/sale/cancel` |
| `ask()`, `askForm()`, `askCancel()` | `post` | `/ask`, `/ask/form`, `/ask/cancel` |
| `displayImage()` | `post` (bytes), `postSource` (URL or base64) | `/display/image` |
| `displayText()`, `displayCarousel()`, `displayClear()`, `displayPop()` | `post` | `/display/*` |
| `printImage()`, `printText()`, `printXml()`, `printAcbr()` | `post` | `/print/*` |
| `log()` | `getAll`, `downloadZip`, `stream` | `/logs`, `/logs/zip/download`, `/logs/stream` |
| `status()`, `info()` | `get` | `/status`, `/info` |
| `restart()`, `notification()` | `post` | `/restart`, `/notification` |

Content types: JSON by default; `/print/xml` `application/text`; `/print/acbr` `text/plain`; images
`application/octet-stream`. Dates arrive as Unix seconds and become `Instant`. `/logs/stream` is SSE with padding and
heartbeat comments, read line by line into `LogStream` (`Iterator<LogEntry>` and `Closeable`).

## Adding an endpoint

1. Run `scripts/sync-openapi.sh`; read the operation in the spec and in the server resource.
2. Fixture in `testing/`, failing test in `src/test/java/br/com/tefip/sdk/`.
3. Model (`read(JsonFields)` and/or `write(JsonWriter)` without nulls), enum with its wire values, endpoint class,
   accessor in `TefIPClient`.
4. Add the call to `testing/contract/ContractCalls.java`; `ContractTest` fails while an operation of the spec has no
   call, or when a request does not match its path, method, content type, query, headers or body schema.
5. `./mvnw spotless:apply`, then `./mvnw verify` and the tests on JDK 8 (`-Dtest.jdk=8`).

## End-to-end test

`src/test/java/br/com/tefip/sdk/endtoend/RealServerTest.java` runs only when `TEFIP_E2E_URL` is set (with
`TEFIP_E2E_USERNAME` and `TEFIP_E2E_PASSWORD`) and refuses port 9050 unless `TEFIP_E2E_ALLOW_PORT_9050=1` (an
emulator only; in `ask` mode its charges wait for a tap on its screen). `TEFIP_E2E_RELAY=1` adapts it to the command relay (no zip, no stream, no `/` in
the card reference). `TEFIP_E2E_BUSY=1` runs only the busy test, for
a server held busy by the harness. Point it at a TEF IP server started for the test (a temporary test in `../tefip`
that binds the real API on loopback with in-memory databases and a simulated acquirer, deleted afterwards), never at
a terminal in use, never with real charges. The main run charges once and reverses once.

## Git

- Commit only when asked. One title line, `:emoji: type: summary` in English (`:sparkles: add: log stream`), no
  body, no co-author.
- Never rewrite history or force-push without being asked.
- SemVer. Release: update the version in `pom.xml` and `example/pom.xml` and `CHANGELOG.md`, run the tests on JDK 8,
  17 and 21 and `./mvnw verify`, then tag `vX.Y.Z`. Publish to Maven Central (`./mvnw deploy -P release`, GPG key and
  Central token required) only when asked.
