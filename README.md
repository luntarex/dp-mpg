# Multi-Provider Payment Gateway

CSE351 Design Patterns – Term Project (Option 3)

A command-line payment module that sends payments to three **simulated** payment providers with different APIs, behind one common interface. It adds access control, logging, fraud checks and retries, and chooses the provider at runtime with a selectable strategy. If a provider has a technical failure, the payment automatically fails over to the next provider.

> All providers are simulations. No real payment APIs or credentials are used.

## Design Patterns

| Pattern | Category | Where | Purpose |
|---|---|---|---|
| Adapter | Structural | `provider/adapter/` | Converts three different provider APIs to the common `PaymentProvider` interface |
| Factory Method | Creational | `provider/ProviderCreator` + one creator per provider, used by `ProviderFactory` | Creates each provider (API + adapter + fee rate) in one place; a new provider is a new creator class |
| Decorator | Structural | `decorator/` | Adds logging, fraud check and retry around each provider |
| Proxy | Structural | `proxy/AccessControlProxy` | Blocks unregistered customers and daily limit violations before the gateway |
| Strategy | Behavioral | `strategy/` | Selects the provider order at runtime (lowest fee, currency based, round robin, preferred) |
| Template Method (supporting) | Behavioral | `provider/adapter/AbstractProviderAdapter`, `strategy/AbstractSelectionStrategy` | Fixes the shared steps once: the currency check of all adapters (each only writes `doPay`) and the currency filter of all strategies (each only writes `order`) |

How a payment flows through the system:

```
CLI -> AccessControlProxy -> PaymentGateway -> ProviderSelectionStrategy (order)
                                  |
                                  v  (tries providers in order, fails over on FAILED)
               LoggingDecorator -> FraudCheckDecorator -> RetryDecorator -> Adapter -> Fake API
```

Details, trade-offs and UML diagrams are in [`docs/design-document.md`](docs/design-document.md).

## Requirements

- **JDK 21 or newer** (check with `java -version`)
- Maven does **not** need to be installed: the Maven Wrapper (`mvnw`) in the repository downloads it on the first run.

## Build, Run and Test

| Task | macOS / Linux | Windows (PowerShell) |
|---|---|---|
| Build | `./mvnw clean package` | `.\mvnw.cmd clean package` |
| Run | `java -jar target/payment-gateway-1.0.jar` | `java -jar target\payment-gateway-1.0.jar` |
| Run (alternative) | `./mvnw exec:java` | `.\mvnw.cmd exec:java` |
| Tests | `./mvnw test` | `.\mvnw.cmd test` |

The project can also be opened directly in IntelliJ IDEA, VS Code (with "Extension Pack for Java") or Eclipse; `pom.xml` is detected automatically.

## Using the CLI

```
1) Make a payment
2) Change strategy
3) Turn a provider on/off (simulation)
4) Transaction history
5) Report
6) Demo mode
0) Exit
```

- Registered customers: `c1` … `c6` (`c9` is not registered).
- Normal test card: `4111111111111111` (press Enter to use it by default).
- Blacklisted card: `4000000000000002`.
- Card declined by GlobalCard: `4000000000000007` (any card ending in `0007`; use USD so the payment goes to GlobalCard).

### Demo mode

Menu option **6** builds a fresh system (all counters, limits and history reset) and runs ready-made scenarios. Enter a scenario number, `A` for all, `R` for the report, `L` for the list, `0` to go back.

| # | Scenario | Expected result |
|---|---|---|
| 1 | Lowest fee, 1,000 TRY | EasyWallet → SUCCESS |
| 2 | Lowest fee, 100 USD | GlobalCard → SUCCESS (only provider supporting USD) |
| 3 | Currency based strategy, 1,000 TRY | QuickPay → SUCCESS (strategy changed, provider changed) |
| 4 | GlobalCard fails twice | FAILED, FAILED, SUCCESS (retry) |
| 5 | EasyWallet offline | EasyWallet FAILED → failover → QuickPay SUCCESS |
| 6 | 6,000 TRY to QuickPay | DECLINED, no failover (DECLINED is final) |
| 7 | 25,000 TRY | BLOCKED by fraud (single transaction limit) |
| 8 | Blacklisted card | BLOCKED by fraud |
| 9 | 4 payments within 60 s | 3 × SUCCESS, 4th BLOCKED by fraud (velocity rule) |
| 10 | 15,000 + 15,000 + 1,000 TRY | 2 × SUCCESS, 3rd BLOCKED by proxy (daily limit 30,000 TRY) |
| 11 | Unregistered customer `c9` | BLOCKED by proxy |
| 12 | Round robin, 3 payments | QuickPay, GlobalCard, EasyWallet |

These scenarios are also verified automatically by `DemoScenariosIntegrationTest`.

## Project Structure

```
src/main/java/com/paygw/
├── Main.java            entry point
├── model/               PaymentRequest, PaymentResult, CurrencyCode, PaymentStatus
├── provider/            PaymentProvider, ProviderType, ProviderFactory, ProviderCreator + creators
│   ├── external/        simulated provider APIs + SimulationControl
│   └── adapter/         AbstractProviderAdapter + one adapter per provider
├── decorator/           Logging, FraudCheck, Retry decorators + FraudRules
├── proxy/               AccessControlProxy + CustomerRegistry
├── strategy/            AbstractSelectionStrategy + four provider selection strategies
├── gateway/             PaymentService, GatewayAdmin, PaymentGateway, TransactionHistory, SystemAssembler
└── cli/                 command-line menu, report printer and demo scenarios
docs/                    design document and UML diagrams
```

## Team

| Member | Responsibility |
|---|---|
| Murat Kazancıoğlu | Adapter, Factory Method, simulated provider APIs, shared models |
| Tamer Emeç | Decorator, Proxy, fraud rules, customer registry |
| Ceylan Eroltu | Strategy, PaymentGateway, transaction history, CLI, demo scenarios, integration |
