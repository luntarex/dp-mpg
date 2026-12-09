## 7. Testing

The project has **89 JUnit 5 tests**, all passing. They run with:

```
./mvnw test          (Windows: .\mvnw.cmd test)
```

| Test class | What it verifies |
|---|---|
| `PaymentRequestTest`, `PaymentResultTest`, `PaymentStatusTest` | Requests are validated and rounded, every request gets a unique ID (or a fixed one in tests), results always have a status, and only `FAILED` is retryable. |
| `SimulatedApiTest` | Turning a simulated API on and off is reported by `isOnline()`; forced failures do not change the online state. |
| `QuickPayAdapterTest`, `GlobalCardAdapterTest`, `EasyWalletAdapterTest` | Each adapter converts amounts and currencies correctly (e.g. 12.34 → 1234 cents) and maps every API response or exception to the right `PaymentStatus`; exceptions never leak out of the adapter. |
| `ProviderFactoryTest` | The factory (through the creators) returns the right adapter, fee rate and type for each `ProviderType`, keeps a working `SimulationControl` for each provider, and fails fast on misuse. |
| `FraudCheckDecoratorTest` | Single transaction limit, blacklisted card and velocity rule each return `BLOCKED` without calling the wrapped provider; the same payment passing through two chains (failover) is counted once; the 60-second window resets. |
| `RetryDecoratorTest` | A provider that fails twice and then succeeds gives `SUCCESS` after 3 attempts; `DECLINED` is not retried. |
| `AccessControlProxyTest` | Unregistered customers and daily limit violations are blocked without reaching the real service; spending is recorded only on `SUCCESS`; the daily total resets on a new day. |
| `StrategyTest` | Each of the four strategies orders the providers as expected, filters out providers that do not support the currency, and never modifies the input list. |
| `PaymentGatewayTest` | Failover happens only on `FAILED` and uses the same request object; `DECLINED` and `BLOCKED` stop immediately; changing the strategy changes the provider used; every attempt is recorded. |
| `TransactionHistoryTest` | The report counts attempts and successes, excludes fraud blocks from the success rate, and converts totals and fees to TRY. |
| `ReportPrinterTest` | The CLI formats the report and the history as tables, and prints a message when there is no data. |
| `DemoScenariosIntegrationTest` | **End-to-end test** of the whole system built by `SystemAssembler`: all 12 demo scenarios give the expected status and provider, both one by one and all in one session. |

**Testing techniques**

- **Recording APIs:** adapter tests use subclasses of the simulated APIs that record what the adapter sent (e.g. the amount in cents), so the conversion itself is verified.
- **Test doubles:** stub providers and services (e.g. `StubProvider`, `ScriptedProvider`, `StubService`) replace real collaborators, so each pattern is tested in isolation.
- **Controllable time:** classes that depend on time take a `java.time.Clock` in their constructor. Tests use a fixed or mutable clock to simulate "60 seconds later" or "the next day" without waiting.
- **No randomness:** the simulated APIs fail only when told to through `SimulationControl`, so every test and every demo run is deterministic.

## 8. AI Tool Usage

All three team members used **Claude** (Anthropic) as a support tool during the project. It was used to:

- discuss and refine the design (which patterns fit, where each check belongs, the order of the decorators),
- generate first versions of classes and unit tests, which were then reviewed, run and adjusted by the team,
- find and explain bugs and edge cases (for example, counting a payment twice in the velocity rule during failover),
- draft and proofread parts of this document and the README.

All code was compiled, run and tested by the team members themselves. Design decisions were discussed and agreed on in the group, and every member has read the full code base and can explain any part of the design and implementation.

## 9. Team Contributions

| Member | Responsibilities |
|---|---|
| Murat Kazancıoğlu | Project skeleton (Maven, Maven Wrapper, shared interfaces and models), simulated provider APIs and `SimulationControl`, **Adapter** (three adapters and the `AbstractProviderAdapter` template method base), **Factory Method** (`ProviderCreator`, three creators, `ProviderFactory`), their unit tests, documentation sections 4.1–4.2 and their sequence diagrams |
| Tamer Emeç | **Decorator** (`PaymentProviderDecorator`, `LoggingDecorator`, `FraudCheckDecorator`, `RetryDecorator`, `FraudRules`), **Proxy** (`AccessControlProxy`, `CustomerRegistry`), their unit tests, documentation sections 4.3–4.4 and their sequence diagrams |
| Ceylan Eroltu | **Strategy** (four selection strategies and the `AbstractSelectionStrategy` template method base), `PaymentGateway` with failover, `GatewayAdmin`, `TransactionHistory` and report, `SystemAssembler`, CLI and demo mode, integration test, README, class diagram, documentation sections 1–3, 4.5, 7–9 and merging the final document |

All members took part in planning, reviewed each other's code before merging, and presented their own part in the video.
