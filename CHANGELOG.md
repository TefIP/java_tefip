# Changelog

## 1.0.0

First release.

### Added
- `TefIPClient` built with `TefIPClient.builder()`, with one accessor per endpoint group and synchronous, thread-safe calls that take an optional per-call `Duration timeout`
- `transaction()` (charge, query, history) and `reversal()`, with `MoneyCallOptions` (`callerName`, timeout)
- `card()` order queue and `CardRequest` factories, with `CardPayment`
- `sale()`, `saleItem()`, `salePayment()`, `saleDiscount()`, `saleAddition()`, `saleFinalize()`, `saleCancel()`
- `ask()`, `askForm()`, `askCancel()`, `displayImage()`, `displayText()`, `displayCarousel()`, `displayClear()`, `displayPop()`
- `printImage()`, `printText()`, `printXml()`, `printAcbr()`, with `TextLine`, `TextCell` and `TextStyle` builders
- `status()`, `info()`, `restart()`, `notification()`, `log()` (list, ZIP download, live stream as a closeable `Iterator`)
- Immutable models with builders and enums for every fixed value; optional response fields as `Optional`; Unix seconds read as `Instant`
- Unchecked exceptions `TefIPValidationException`, `TefIPRequestException` and `TefIPUnexpectedResponseException`, with `isOutcomeUnknown()`
- Positive BRL `BigDecimal` amounts with at most 2 decimals, refused before sending, never rounded
- Charges and reversals sent once, without retry, redirect or connection reuse, ignoring the client timeout
- Default transport over `HttpURLConnection`, with charges, reversals and PATCH over the SDK's own HTTP/1.1 exchange, behind the `TefIPTransport` interface
- Charges and reversals over plain `http` on Android follow the app's network security config (cleartext refused before sending)
- No runtime dependencies; Java 8 bytecode, checked against the Java 8 and Android API 26 signatures
