## 1. Overview

### 1.1 Purpose

An online shop usually works with more than one payment provider. Each provider has its own API: different method names, different units (cents vs. lira), different ways of reporting errors (return codes, booleans, exceptions). On top of the provider calls, the shop needs the same cross-cutting checks for every payment (logging, fraud detection, retries), access control for customers, and a way to decide which provider to use for each payment.

This project is a **Multi-Provider Payment Gateway**: a command-line application that hides three simulated payment providers (QuickPay, GlobalCard, EasyWallet) behind one common interface, adds these checks in layers, and chooses the provider at runtime. All providers are simulations; no real payment APIs or credentials are used.

### 1.2 Distinguishing Features

- **Automatic failover.** If a provider has a technical failure, the payment is automatically sent to the next provider in the order chosen by the current strategy.
- **Failure types are distinguished.** A technical error (`FAILED`) is retried and fails over; a provider's business rejection (`DECLINED`) and a security block (`BLOCKED`) are final. This mirrors the "soft decline / hard decline" distinction used by real payment systems.
- **Fraud rules shared across providers.** The velocity rule ("no more than 3 payments per customer within 60 seconds") is shared by all provider chains and counts each payment only once, even when it fails over to another provider.
- **Two-level design.** Access control (Proxy) protects the whole payment service once per payment; logging, fraud and retry (Decorators) wrap each provider separately.
- **Reproducible demo.** The simulated APIs contain no randomness. Failures are triggered on purpose through a `SimulationControl` interface, so the 12 built-in demo scenarios give the same result every time. The same scenarios are verified automatically by an integration test.

### 1.3 Design Patterns Used

| Pattern | Category | Role in the system |
|---|---|---|
| Adapter | Structural | Converts each provider API to the common `PaymentProvider` interface |
| Factory Method | Creational | One creator class per provider decides which API and adapter are made (and the fee rate) |
| Decorator | Structural | Adds logging, fraud checks and retries around each provider |
| Proxy | Structural | Controls access to the payment service (registered customers, daily limit) |
| Strategy | Behavioral | Chooses the order in which providers are tried; replaceable at runtime |
| Template Method (supporting) | Behavioral | Fixes the shared steps of all adapters (currency check) and of all strategies (currency filter); subclasses only fill in their own step |

## 2. Functional Requirements and User Interactions

### 2.1 Functional Requirements

| ID | Requirement |
|---|---|
| FR1 | The user can make a payment by entering a customer ID, amount, currency (TRY, USD, EUR) and card number. |
| FR2 | The system sends the payment to a provider that supports its currency. |
| FR3 | The user can change the provider selection strategy at runtime (Lowest Fee, Currency Based, Round Robin, Preferred Provider). |
| FR4 | A technical failure is retried up to 3 times on the same provider, then the payment fails over to the next provider. |
| FR5 | Payments from unregistered customers, and payments that exceed a customer's daily limit, are blocked before reaching any provider. |
| FR6 | Payments over the single transaction limit, payments with a blacklisted card, and too many payments in a short time are blocked by fraud rules. |
| FR7 | Every provider attempt is recorded. The user can list the transaction history and see a report per provider (attempts, success rate, total amount and total fee in TRY). |
| FR8 | The user can turn a simulated provider on or off to observe retry and failover. |
| FR9 | A demo mode runs 12 ready-made scenarios on a fresh system. |
| FR10 | Invalid input never crashes the program; an error message is shown and the menu is displayed again. |

### 2.2 User Interactions (CLI)

```
1) Make a payment
2) Change strategy
3) Turn a provider on/off (simulation)
4) Transaction history
5) Report
6) Demo mode
0) Exit
```

| Menu | Input | Output |
|---|---|---|
| 1 | Customer ID, amount, currency (default TRY), card number (default test card) | Log lines of every layer, then the result: status, provider, transaction ID or reason |
| 2 | Strategy number; for Preferred Provider, also the provider | Confirmation of the new strategy |
| 3 | Provider number | New state of the provider (online/offline) |
| 4 | – | Table of all provider attempts |
| 5 | – | Report per provider |
| 6 | Scenario number (1–12), `A` (all), `R` (report), `L` (list), `0` (back) | The scenario's title, expected result, logs and actual result |

Every layer prints one tagged log line (`[PROXY]`, `[GATEWAY]`, `[LOG]`, `[FRAUD]`, `[RETRY]`, `[ADAPTER]`), so the path of a payment through the patterns can be followed on the screen.

## 3. Architecture

### 3.1 Payment Flow

```
PaymentCli
   |  PaymentService
   v
AccessControlProxy ............ PROXY      (once per payment: registered? daily limit?)
   |
   v
PaymentGateway ................ STRATEGY Context
   |-- asks ProviderSelectionStrategy for an ordered list of providers
   |-- tries them in order, fails over only on FAILED
   |
   |  PaymentProvider (one chain per provider)
   v
LoggingDecorator .............. DECORATOR
   v
FraudCheckDecorator ........... DECORATOR  (uses the shared FraudRules)
   v
RetryDecorator ................ DECORATOR  (up to 3 attempts on FAILED)
   v
QuickPayAdapter / GlobalCardAdapter / EasyWalletAdapter ... ADAPTER
   v
QuickPayApi / GlobalCardApi / EasyWalletApi ............... simulated external APIs

ProviderFactory creates the adapters through one ProviderCreator per provider (Factory Method);
SystemAssembler wires everything together.
```

### 3.2 Two Levels: Service and Provider

- **Service level (`PaymentService`).** One `AccessControlProxy` stands in front of the `PaymentGateway`. Whether a customer may pay at all does not depend on the provider, so it is checked once per payment. A blocked request never reaches the gateway: no strategy runs, no provider is called, nothing is written to the history.
- **Provider level (`PaymentProvider`).** Every provider has its own decorator chain. Retrying is provider-specific (retrying QuickPay has nothing to do with GlobalCard), so these decorators are wrapped around each provider separately.

Because the Proxy and the Decorators wrap **different interfaces**, the difference between the two patterns is visible in the structure, not only in their intent.

**The proxy cannot be bypassed.** `PaymentGateway` implements two interfaces: `PaymentService` (payments) and `GatewayAdmin` (change the strategy, read the history). The CLI receives the gateway only as a `GatewayAdmin`, which has no `process(...)` method, so sending a payment directly to the gateway and skipping the proxy is a compile error (Interface Segregation Principle).

### 3.3 Order of the Decorators

The chain is `Logging → FraudCheck → Retry → Adapter`, and this order is deliberate:

- **Logging is outermost**, so attempts blocked by fraud are logged too.
- **FraudCheck is outside Retry**, so a payment is checked once; retries do not count as new payments for the velocity rule.
- **Retry is innermost**, so it only repeats the provider's technical failure.

The order is defined in one place, `SystemAssembler.build(...)`.

### 3.4 Shared State

- `FraudRules` is created **once** and given to the `FraudCheckDecorator` of all three providers, so the velocity counter is not split between providers. During failover the same `PaymentRequest` object (same `paymentID`) passes through a second chain; `FraudRules` counts each `paymentID` only once.
- `CustomerRegistry` lives inside the single proxy. The daily total increases only when the gateway's final result is `SUCCESS`.

### 3.5 Result Statuses and Error Handling

Expected outcomes are returned as values (`PaymentResult.status`), not thrown as exceptions:

| Status | Meaning | Retry / failover? |
|---|---|---|
| `SUCCESS` | Payment completed | – |
| `FAILED` | Technical error (provider unavailable) | Yes |
| `DECLINED` | Provider rejected the payment (e.g. over its limit) | No |
| `BLOCKED` | Blocked by the proxy or by fraud rules | No |

Exceptions thrown by the simulated APIs are caught in the adapters and converted to a status. Invalid input (e.g. a negative amount) throws an exception in the `PaymentRequest` constructor, which the CLI catches and reports.

### 3.6 Providers and Limits

| Provider | Currencies | Fee | Rejects (DECLINED) when |
|---|---|---|---|
| QuickPay | TRY | 2.0 % | the amount exceeds 5,000 TRY |
| GlobalCard | TRY, USD, EUR | 2.9 % | the card number ends with `0007` |
| EasyWallet | TRY, EUR | 1.5 % | the amount exceeds 50,000 TRY |

| Rule | Value | Result |
|---|---|---|
| Fraud: single transaction limit | 20,000 TRY | BLOCKED |
| Fraud: blacklisted card | `4000000000000002` | BLOCKED |
| Fraud: velocity | 4th payment of a customer within 60 seconds | BLOCKED |
| Proxy: registered customers | `c1` … `c6` | otherwise BLOCKED |
| Proxy: daily limit | 30,000 TRY per customer (successful payments only) | BLOCKED |
| Retry | at most 3 attempts per provider | – |

All limits are compared in TRY. Exchange rates are fixed for the simulation (1 USD = 51 TRY, 1 EUR = 55 TRY).
