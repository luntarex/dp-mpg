# Multi-Provider Payment Gateway
## Design Document

**Course:** CSE351 Design Patterns – Term Project (Option 3: Multi-Provider Payment Gateway)
**Team:** Murat Kazancıoğlu · Tamer Emeç · Ceylan Eroltu
**Language / tools:** Java 21, Maven, JUnit 5, PlantUML
**Source code:** https://github.com/luntarex/dp-mpg
**Video presentation:** unlisted YouTube video, link submitted together with this document

### Contents

1. Overview
2. Functional Requirements and User Interactions
3. Architecture
4. Design Patterns (4.1 Adapter · 4.2 Factory Method · 4.3 Decorator · 4.4 Proxy · 4.5 Strategy)
5. Pattern Mapping Table
6. Class Diagram
7. Testing
8. AI Tool Usage
9. Team Contributions
10. Known Limitations and Future Work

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

## 4. Design Patterns

The project uses **five GoF patterns**: Adapter, Factory Method, Decorator, Proxy and Strategy. **Template Method** is also used as a supporting pattern inside the adapters and the strategies. For each pattern we describe the problem, our solution, the trade-offs (alternatives, why we chose it, what it costs) and a sequence diagram of its participants.

### 4.1 Adapter

#### 4.1.1 Problem

Our gateway works with three payment providers. Each provider has its own API, and the three APIs look nothing alike:

| API | Method | Amount | Currency | Card / account | How it reports errors |
|---|---|---|---|---|---|
| `QuickPayApi` | `boolean sendPayment(String cardNo, double amount)` | `double`, in TL | no parameter (TRY only) | card number | returns `false` if the payment is declined, throws `QuickPayUnavailableException` if the service is down |
| `GlobalCardApi` | `GlobalCardResponse charge(long amountInCents, String currencyCode, Map<String,String> cardData)` | `long`, in cents | `String` ("USD") | a map with the key `"number"` | never throws; returns a code: `"00"` approved, `"07"` declined, `"61"` service down |
| `EasyWalletApi` | `String transfer(String walletID, BigDecimal amountInTRY)` | `BigDecimal`, always in TRY | no parameter (TRY amount) | wallet ID | returns a reference if it works, throws `WalletException` with a `retryable` flag if it fails |

The rest of our system uses one simple model: a `PaymentRequest` with a `BigDecimal` amount and a `CurrencyCode`, and a `PaymentResult` with a `PaymentStatus` (`SUCCESS`, `FAILED`, `DECLINED`, `BLOCKED`).

Without adapters, `PaymentGateway` would have to know all three APIs. It would convert amounts in three different ways, catch two kinds of exceptions and read response codes, all in one long `if/else` block. Every new provider would mean changing the gateway, and the strategies and decorators could not treat the providers the same way.

#### 4.1.2 Solution

We put all three APIs behind one interface, `PaymentProvider` (the Target):

```java
public interface PaymentProvider {
    PaymentResult pay(PaymentRequest request);
    ProviderType getType();
    String getName();
    BigDecimal getFeeRate();
    Set<CurrencyCode> supportedCurrencies();
}
```

Each provider gets an **object adapter**. The adapter implements `PaymentProvider` and takes its API (the Adaptee) in the constructor. When `pay` is called, the adapter turns our request into what the API wants, calls the API, and turns the API's answer back into a `PaymentResult`.

**Shared steps in one place (Template Method).** Some work is the same for every adapter: rejecting a currency the provider does not support, and returning the type, name, fee rate and currency list. We put it in the abstract class `AbstractProviderAdapter`. Its `pay` method is a *template method*: it is `final`, it checks the currency the same way for every provider, and then calls the hook `doPay`. Each adapter only writes `doPay`, which is the real adapting work: converting the request and mapping the answer.

```java
public final PaymentResult pay(PaymentRequest request) {
    if (!currencies.contains(request.getCurrency())) {
        return PaymentResult.declined(getName(), getName() + " does not support " + request.getCurrency());
    }
    return doPay(request);   // each adapter converts for its own API here
}
```

Before this, two adapters wrote the currency check themselves and GlobalCard had none at all. Now no adapter can forget it.

| Adapter | What it changes on the way in | What it changes on the way out |
|---|---|---|
| `QuickPayAdapter` | Accepts only TRY; other currencies are declined by the base class and the API is not called. `BigDecimal` becomes `double`. | `true` → `SUCCESS`, `false` → `DECLINED`, `QuickPayUnavailableException` → `FAILED`. The API gives no transaction ID, so the adapter makes one (`QP-` + UUID). |
| `GlobalCardAdapter` | The amount becomes cents with `movePointRight(2)` (12.34 → 1234). `CurrencyCode` becomes a `String`. The card number goes into a map. | `"00"` → `SUCCESS`, `"07"` → `DECLINED`, any other code (`"61"`) → `FAILED`. The codes are named constants in `GlobalCardApi` (`APPROVED`, `DO_NOT_HONOR`, `UNAVAILABLE`). The reference and the message are copied from the response. |
| `EasyWalletAdapter` | Accepts TRY and EUR (checked by the base class). The amount becomes its TRY value (100 EUR → 5,500 TRY). The card number is used as the wallet ID. | A returned reference → `SUCCESS`. `WalletException`: retryable → `FAILED`, not retryable → `DECLINED`. |

Each adapter prints what it changed with an `[ADAPTER]` line (for example `[ADAPTER] 12.34 USD -> 1234 cents`), so you can follow it in the demo.

**Design decision: exceptions stop at the adapter.** Our fake APIs throw exceptions, just like real third-party libraries. Each adapter catches them and returns a status instead. Because of this, nothing above the adapter (decorators, gateway, proxy) needs a `try/catch`. Each adapter also decides, in one place, whether a problem is `FAILED` (a technical error, so we can try again or switch provider) or `DECLINED` (the provider said no, so we stop). `RetryDecorator` and the gateway's failover both depend on this difference.

**Why the adapter writes QuickPay's decline message.** QuickPay only returns `false` and never says why. Its only reason to decline is its 5,000 TRY limit, so the adapter returns `DECLINED` with the message "Declined by QuickPay (amount may exceed provider limit)". GlobalCard sends its own message ("Do not honor"), so that adapter just passes it on.

The adapters also add things the APIs do not have at all: the provider's type (`getType()`, so other code identifies a provider by its `ProviderType` and never by comparing names), its display name (taken from that type), the fee rate (given by the provider's creator, see 4.2) and the list of supported currencies. The strategies use these to put the providers in order.

The three fake APIs share their simulation code through the abstract class `SimulatedApi` (on/off state and forced failures), so we did not have to copy the same code three times. The downside is that all three APIs extend the same base class, which real third-party APIs would never do. Since these APIs are only simulations, we were fine with that.

In the demo, scenario 2 shows a 100 USD payment turned into 10,000 cents and sent to GlobalCard. Scenario 5 shows an EasyWallet exception turned into `FAILED`, tried again, and then sent to QuickPay instead.

#### 4.1.3 Trade-offs

**Other options we looked at**

| Option | Why we did not use it |
|---|---|
| Calling each API straight from `PaymentGateway` with `if/else` | The gateway would depend on three real API classes and hold all the conversion and error code. A new provider would mean changing the gateway (breaks the Open/Closed Principle), and the strategies and decorators would have no shared type to work with. |
| Class adapter (the adapter extends the API class) | Java has no multiple inheritance, so the adapter would be stuck with one API class. The API's own methods (`charge`, `transfer`) would also be public on the adapter, so other code could skip the conversion. |
| Making the APIs implement `PaymentProvider` themselves | In real life, provider APIs belong to other companies and we cannot change them. We kept that rule on purpose. |

**Why we chose an object adapter**

- It uses composition instead of inheritance, so the adapter only shows `PaymentProvider` to the outside.
- It is easy to test: the unit tests give the adapter a small subclass of the API that records what it received. This way we can check that 12.34 USD really arrives as 1234 cents, or that a USD payment never reaches QuickPay.
- A new provider only needs a new adapter class. The gateway, strategies and decorators stay the same.

**What it costs**

- One extra class for each provider, and one more layer on every call.
- The shared base class adds one level of inheritance. An adapter that needed a very different flow (for example, no currency check) could not change `pay`, because it is `final`; it would have to implement `PaymentProvider` directly instead.
- Some details get lost. GlobalCard's codes are reduced to three statuses, and since QuickPay never says why it declines, the adapter's message is only a good guess.
- Money conversion needs care. QuickPay wants a `double`, which can lose precision. We only convert at this one point; the rest of the system keeps using `BigDecimal`.

#### 4.1.4 Sequence Diagram

![Adapter sequence diagram](diagrams/seq-adapter.png)

The diagram shows two cases. (1) A 12.34 USD payment reaches `GlobalCardAdapter.pay`, which it inherits from `AbstractProviderAdapter`: the currency check passes, so the `doPay` hook runs, turns the amount into 1234 cents for GlobalCard, and maps the answer `"00"` to `SUCCESS`. (2) EasyWallet throws a `WalletException`; the adapter catches it and returns `FAILED`, so `RetryDecorator` tries again, and no exception ever reaches the upper layers.

### 4.2 Factory Method

#### 4.2.1 Problem

Setting up a provider takes more than one `new`. For each provider we have to:

1. create the fake API,
2. create the matching adapter and give it the API and the provider's fee rate,
3. keep a link to the API, because the demo and the tests need to turn it off or make it fail (`setOnline(false)`, `forceNextFailures(n)`).

If we wrote this code everywhere a provider is needed, that code would depend on six real classes, the fee rates would be copied to several places, and the API objects would be hidden inside the adapters with no way to reach them for the simulation.

Putting all of it into one `switch` is better, but not good enough: every new provider would mean editing the same block, and the three steps above would be written again in every `case`.

#### 4.2.2 Solution

The three steps are always the same; only *which* API and *which* adapter change. So we wrote the steps once, in the abstract class `ProviderCreator` (the Creator), and left the two "which" questions to its subclasses through two **factory methods**:

```java
abstract class ProviderCreator<A extends SimulatedApi> {
    protected abstract A createApi();                          // factory method
    protected abstract PaymentProvider createAdapter(A api);   // factory method

    final Created create() {                                   // the same for every provider
        A api = createApi();
        return new Created(createAdapter(api), api);           // record(provider, control)
    }
}
```

Each provider has one small ConcreteCreator that answers the two questions and holds the provider's fee rate:

```java
class EasyWalletCreator extends ProviderCreator<EasyWalletApi> {
    private static final BigDecimal FEE_RATE = new BigDecimal("0.015");

    protected EasyWalletApi createApi() { return new EasyWalletApi(); }
    protected PaymentProvider createAdapter(EasyWalletApi api) { return new EasyWalletAdapter(api, FEE_RATE); }
}
```

`ProviderFactory` is the only entry point the rest of the program uses. It finds the right creator for a `ProviderType`, calls `create()`, saves the API's simulation control, and returns the adapter:

```java
ProviderFactory factory = new ProviderFactory();
PaymentProvider easyWallet = factory.create(ProviderType.EASYWALLET);
```

- **The caller does not know the real classes.** `SystemAssembler` just loops over `ProviderType.values()` and never names an adapter, API or creator class.
- **The right API always goes to the right adapter.** The type parameter `A` ties them together: `EasyWalletCreator` can only pass an `EasyWalletApi` to `createAdapter`. Mixing them up is a compile error, not a bug found at runtime.
- **Encapsulate what varies: the fee rates.** A fee rate is a business deal with the provider; it has nothing to do with converting API calls. So it is not hard-coded inside the adapters. Each creator passes its provider's rate to the adapter's constructor. If a deal changes, we change one line in one creator and no adapter.
- **The compiler checks that no provider is forgotten.** The factory picks the creator with a `switch` expression that has no `default` branch. If someone adds a new `ProviderType` but no creator for it, the code does not compile.
- **Simulation controls.** The factory saves every API it creates in an `EnumMap<ProviderType, SimulationControl>`. `getControl(type)` returns the same object the adapter uses, so `getControl(EASYWALLET).setOnline(false)` makes the next EasyWallet payment fail. The map stores the API as a `SimulationControl`, so the demo can only call `setOnline`, `isOnline` and `forceNextFailures`; it cannot send a payment without going through the adapter (Interface Segregation).
- **Mistakes fail fast.** One factory makes each provider only once, so every control belongs to exactly one adapter. Asking for a control before the provider exists, or creating the same provider twice, throws an `IllegalStateException` instead of quietly returning `null` or replacing the saved control.
- **The factory returns plain adapters.** Wrapping them with decorators (Logging → Fraud → Retry) is done by `SystemAssembler`. This way the factory does not depend on the decorator code, and the two parts can change separately.

In the demo, scenarios 4 and 5 use `getControl(...)` to make GlobalCard fail twice and to turn EasyWallet off. The CLI menu option "Turn a provider on/off" uses the same method.

#### 4.2.3 Trade-offs

**Other options we looked at**

| Option | Why we did not use it |
|---|---|
| Using `new` everywhere a provider is needed | The setup code and the fee rates would be spread around, the caller would depend on the real classes, and there would be no way to reach the API objects for the simulation. |
| Simple Factory (one `switch` that does all the work) | This was our first version. It is shorter, but every `case` repeats the same three steps, every new provider means editing that block, and it is an idiom rather than one of the GoF patterns. |
| Abstract Factory | Each creator does make two related objects (an API and its adapter), which looks close to it. But the client only ever wants one product, `PaymentProvider`; the API is a part of that product, not a second product the client uses. An Abstract Factory would add a second product interface that nobody needs. |
| A dependency-injection framework | Too heavy for a console app with three providers. |

**Why we chose Factory Method**

- The creation steps are written once, in `ProviderCreator`, and never change. A new provider is a new ConcreteCreator (Open/Closed Principle).
- Each creator is a few lines long and only knows its own provider, so it is easy to read and easy to explain.
- The caller only depends on `PaymentProvider` and `ProviderType` (Dependency Inversion).

**What it costs**

- More classes: one abstract creator and one creator per provider, four classes in total, for work that a `switch` could also do.
- The factory is not fully closed to changes: a new provider still needs one line in the factory's `switch` (and a new `ProviderType` value). The compiler reminds us, so it cannot be forgotten.
- Keeping the simulation controls is an extra job that only exists because our providers are fake. A real system would not need it.
- The adapter constructors are `public`, because the unit tests create adapters directly with stub APIs. So "always use the factory" is a team rule; the compiler does not force it.

#### 4.2.4 Sequence Diagram

![Factory Method sequence diagram](diagrams/seq-factory.png)

The diagram shows two steps. (1) `SystemAssembler` asks the factory for EasyWallet; the factory picks `EasyWalletCreator`, whose two factory methods create the API and the adapter with its fee rate; the factory saves the API as a simulation control and returns the adapter. (2) The demo gets the same API object through `getControl` and turns it off.

### 4.3 Decorator

#### 4.3.1 Problem

Every payment that goes to a provider needs extra work around the actual call:

- **Logging:** write what was sent, what came back and how long it took.
- **Fraud check:** stop the payment before any provider is charged if it breaks a rule (more than 20,000 TRY in one payment, a blacklisted card, or more than 3 payments by the same customer within 60 seconds).
- **Retry:** if the provider has a technical failure (`FAILED`), try the same provider again, up to 3 times in total.

This work is the same for all three providers, and it has nothing to do with converting API calls. If we wrote it inside each adapter, the same code would be copied three times and every adapter would do four jobs at once. If we used inheritance (`LoggingQuickPayAdapter`, `RetryingLoggingQuickPayAdapter`, ...), we would need a new class for every combination and every provider. If we put it into `PaymentGateway`, the gateway would grow with every new check, and its failover loop would be mixed with logging and retry loops.

We also want to switch a behaviour on or off, or change the order of the steps, without touching the adapters or the gateway.

#### 4.3.2 Solution

Each extra behaviour is a **decorator**: an object that implements the same `PaymentProvider` interface as the adapter, holds the next `PaymentProvider` inside it, and adds its own work before or after passing the call on. Because a decorator *is* a `PaymentProvider`, it can wrap an adapter or another decorator, and the gateway cannot tell the difference.

The abstract class `PaymentProviderDecorator` forwards every method to the wrapped object unchanged:

```java
public abstract class PaymentProviderDecorator implements PaymentProvider {
    protected final PaymentProvider wrapped;

    public PaymentResult pay(PaymentRequest request) { return wrapped.pay(request); }
    public ProviderType getType()                     { return wrapped.getType(); }
    public String getName()                          { return wrapped.getName(); }
    // getFeeRate() and supportedCurrencies() are forwarded the same way
}
```

Each concrete decorator only overrides `pay`, the one method whose behaviour it changes:

| Decorator | What it adds |
|---|---|
| `LoggingDecorator` | Prints `[LOG] ->` with the provider and the request, calls the wrapped provider, then prints `[LOG] <-` with the status and the time taken (measured with `System.nanoTime()`). |
| `FraudCheckDecorator` | Asks `FraudRules` whether the request breaks a rule. If it does, it returns `BLOCKED` at once and **does not call** the wrapped provider. The result names no provider, because no provider saw the request. |
| `RetryDecorator` | Calls the wrapped provider; while the result is retryable (`FAILED`) and the limit is not reached, it calls again. `DECLINED`, `BLOCKED` and `SUCCESS` are returned right away. |

`SystemAssembler` builds one chain per provider, from the inside out:

```java
PaymentProvider p = factory.create(type);   // the adapter
p = new RetryDecorator(p, 3);
p = new FraudCheckDecorator(p, fraudRules);
p = new LoggingDecorator(p);                // outermost: the gateway calls this one
```

So a call travels **Logging → FraudCheck → Retry → Adapter**. The order matters (see also section 3.3):

- **Logging is outermost**, so attempts blocked by fraud are logged too, and the time shown includes all retries.
- **FraudCheck is outside Retry**, so a payment is checked once, and retries are not counted as new payments by the velocity rule.
- **Retry is innermost**, so it only repeats the provider's own technical failure.

**One shared `FraudRules`.** All three `FraudCheckDecorator`s use the same `FraudRules` object. If each chain had its own, a customer's payments would be split over three counters and the velocity rule could be avoided. During failover the same request (same `paymentID`) passes through a second chain; `FraudRules` remembers which `paymentID`s it has already counted, so a failover is counted once. Those IDs are removed again when they leave the 60-second window, so the memory does not grow forever.

**What "check" records.** `FraudRules.check` is not a pure question: a request that passes the amount and blacklist rules is recorded for the velocity rule. A request blocked by the velocity rule is recorded too, so a customer who keeps trying stays blocked until older payments leave the window. The rule settings (limit, blacklist, window, maximum count) have defaults but can be passed in the constructor, which the tests use.

In the demo, scenario 4 shows `RetryDecorator` turning two GlobalCard failures into a success, scenario 5 shows three EasyWallet failures followed by a failover, and scenarios 7, 8 and 9 show each fraud rule stopping a payment before any provider is called.

#### 4.3.3 Trade-offs

**Other options we looked at**

| Option | Why we did not use it |
|---|---|
| Writing logging, fraud and retry inside each adapter | The same code three times, and each adapter would mix API conversion with three unrelated jobs (breaks the Single Responsibility Principle). |
| Subclasses for each combination (`RetryingQuickPayAdapter`, ...) | The number of classes grows with every provider and every combination, and the order cannot be changed at runtime. |
| Putting the checks into `PaymentGateway` | The gateway would mix "which provider, and when to fail over" with logging, fraud and retry loops. A new check would always mean changing the gateway (breaks the Open/Closed Principle). |
| Chain of Responsibility | It has the same "object holds the next object" shape. But in Chain of Responsibility usually one handler deals with the request and the rest are skipped. Here every layer does its own work and passes the call on; only the fraud check sometimes stops early. Decorator describes this better. |

**Why we chose Decorator**

- Each behaviour lives in one small class that can be read and tested on its own (`FraudCheckDecoratorTest`, `RetryDecoratorTest` use a stub provider, no real adapter).
- Adapters and the gateway do not change when a behaviour is added, removed or moved; only `SystemAssembler` changes.
- Because every layer is a `PaymentProvider`, the gateway and the strategies work with decorated providers exactly as with bare adapters.

**What it costs**

- More objects per call: each payment passes through four objects per provider, and stack traces get deeper.
- The order is important but only written in `SystemAssembler`; the compiler cannot check it. A wrong order (for example Retry outside FraudCheck) would still compile.
- A decorated provider is not the adapter object itself, so code must not check `instanceof QuickPayAdapter`. We identify providers with `getType()`, which the decorators forward.
- **The fraud check sits at provider level, although fraud is about the payment, not the provider.** We put it in the provider chain to keep all cross-cutting checks in one place, but this has a price:
  - During failover the same request is checked again by the next chain, which is why `FraudRules` has to remember counted `paymentID`s.
  - The transaction history records a fraud block as an attempt of the first provider in the order, so the report's "Blocked" column shows it under a provider that never saw the request.
  - A cleaner design would make the fraud check a decorator of `PaymentService` placed between the proxy and the gateway, so it runs exactly once per payment and the `paymentID` memory would not be needed. We kept the current design because it was already tested and working, and the deadline was close.
- Shared state (`FraudRules`) is not thread-safe. This is fine for our single-threaded CLI, but a server would need synchronisation.

#### 4.3.4 Sequence Diagram

![Decorator sequence diagram](diagrams/seq-decorator.png)

The diagram shows three cases. (1) A normal payment passes through Logging, FraudCheck and Retry to `GlobalCardAdapter` and back; each layer adds its work and the adapter never notices the layers. (2) A blacklisted card: `FraudCheckDecorator` returns `BLOCKED` at once, so `RetryDecorator` and the adapter are never called. (3) A technical failure: `RetryDecorator` calls the adapter again, and Logging and FraudCheck only see one call and one final result.

### 4.4 Proxy

#### 4.4.1 Problem

Before the system does any work for a payment, two questions must be answered:

1. **Is this a registered customer?** Unknown customers may not pay at all.
2. **Is the customer still under the daily limit?** A customer may spend at most 30,000 TRY per day (all currencies are compared by their TRY value). The total starts again from zero every day.

These questions do not depend on the provider, so they should be asked **once per payment**, not once per provider. A payment that fails them should cost nothing: no strategy should run, no provider should be called and nothing should be written to the transaction history.

We did not want to put these checks into `PaymentGateway`: its job is choosing providers and failing over, and access rules would be a second, unrelated job. Putting them into the CLI would be worse: every client (the menu, the demo mode, a future API) would have to remember to call them, and one that forgot would skip the rules.

#### 4.4.2 Solution

All clients talk to the payment system through one small interface, `PaymentService` (the Subject):

```java
public interface PaymentService {
    PaymentResult process(PaymentRequest request);
}
```

`PaymentGateway` implements it and does the real work (the RealSubject). `AccessControlProxy` implements the same interface, holds the real service inside it, and stands in front of it. This is a **protection proxy**: it decides whether the call may reach the real object.

```java
public PaymentResult process(PaymentRequest request) {
    if (!registry.isRegistered(customerID))      return PaymentResult.blocked("customer not registered");
    if (!registry.canSpend(customerID, amountTry)) return PaymentResult.blocked("daily limit exceeded");

    PaymentResult result = real.process(request);   // only now does the gateway run
    if (result.isSuccess()) {
        registry.recordSpending(customerID, amountTry);
    }
    return result;
}
```

- **The client cannot tell the difference.** `SystemAssembler` gives the CLI and the demo the proxy as a `PaymentService`, so they call `process(...)` exactly as they would on the gateway.
- **Only successful payments use up the limit.** A `DECLINED` or `FAILED` payment does not count towards the daily total; the customer did not actually pay.
- **The limit is checked against the TRY value**, so 100 USD counts as 5,100 TRY.
- **Time comes from an injected `Clock`.** `CustomerRegistry` resets a customer's total when the date changes, and the tests move a fake clock forward one day instead of waiting.
- **Settings can be passed in.** The registered customers and the daily limit have defaults (`c1`–`c6`, 30,000 TRY), but `CustomerRegistry` also accepts them in its constructor, which the tests use.
- A blocked result names no provider (`PaymentResult.blocked(...)`), because no provider was involved.

**Proxy and Decorator look alike but wrap different things.** Both hold an object with the same interface and add work around the call. Here the difference is also visible in the structure: the proxy wraps the whole service (`PaymentService`) once and decides *whether* the call may happen; the decorators wrap each provider (`PaymentProvider`) and add behaviour to a call that does happen (see section 3.2).

In the demo, scenario 10 shows two payments of 15,000 TRY passing and a third payment of 1,000 TRY being blocked by the daily limit, and scenario 11 shows an unregistered customer (`c9`) being blocked before the gateway is reached.

#### 4.4.3 Trade-offs

**Other options we looked at**

| Option | Why we did not use it |
|---|---|
| Checks inside `PaymentGateway` | The gateway would mix access rules with provider selection and failover (breaks the Single Responsibility Principle), and could not be tested without them. |
| Checks in the CLI | Every client would have to repeat them; a client that forgets skips the rules. The rules would not be part of the payment system itself. |
| A decorator on each provider | These rules are about the customer, not the provider. As provider decorators they would run again for every provider tried during failover, and a blocked payment would still go through the strategy first. |
| A chain of separate rule objects | Useful if there were many rules. With two rules it would add classes without making anything clearer. |

**Why we chose Proxy**

- The rules are applied in one place, before anything else happens, for every client.
- The gateway stays unaware of customers and limits, and the proxy can be tested with a stub service (`AccessControlProxyTest` uses `StubService`, not the real gateway).
- Clients depend only on `PaymentService`, so the proxy could be removed or replaced without changing them.

**What it costs**

- One more layer on every payment.
- **The real object must stay hidden, or the proxy can be bypassed.** The CLI also needs the gateway to change the strategy and read the report. In our first version it received the concrete `PaymentGateway`, which is itself a `PaymentService`, so code could call `process(...)` on it and skip the checks; only a comment prevented this. We fixed it with a separate management interface, `GatewayAdmin`, which has no `process(...)` method. The CLI now gets the gateway only as a `GatewayAdmin`, so bypassing the proxy is a compile error (Interface Segregation). The cost is one more interface.
- **Check, then act.** `canSpend` and `recordSpending` are separate calls with the payment in between. With one thread this is safe. With several threads two payments could both pass the check and together exceed the limit; a real system would reserve the amount first and release it if the payment fails.
- Registered customers and daily totals live in memory and are lost when the program stops. This is fine for a simulation.

#### 4.4.4 Sequence Diagram

![Proxy sequence diagram](diagrams/seq-proxy.png)

The diagram shows three cases. (1) An unregistered customer: the proxy returns `BLOCKED` and the gateway is never called. (2) A customer who has already spent 29,500 TRY today tries to pay 1,000 TRY: 30,500 is over the limit, so the payment is blocked. (3) The same customer pays 500 TRY: the total would be exactly 30,000, which is allowed, so the proxy passes the call to the gateway and records the spending after the `SUCCESS` result.

### 4.5 Strategy

#### 4.5.1 Problem

The gateway works with three providers (QuickPay, GlobalCard, EasyWallet). Which provider should be tried first is a business decision, and that decision changes:

- To keep costs low, the cheapest provider should be used.
- For some currencies, a specific provider is preferred (a local provider for TRY, an international card provider for USD).
- To spread the load, payments should be distributed across providers.
- Sometimes a merchant wants to use one particular provider.

If all of these rules were written inside `PaymentGateway` with `if/else` or `switch` blocks, the gateway would grow every time a new rule is added, every change would risk breaking the payment flow, and the rule could not be changed while the program is running.

#### 4.5.2 Solution

Each selection algorithm is put into its own class behind a common interface, `ProviderSelectionStrategy`. `PaymentGateway` (the Context) holds a reference to the current strategy and delegates the "in which order?" decision to it. The strategy can be replaced at runtime with `setStrategy(...)`.

```java
public interface ProviderSelectionStrategy {
    List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers);
    String getName();
}
```

| Class | Behaviour |
|---|---|
| `LowestFeeStrategy` | Sorts providers by fee rate, cheapest first. |
| `CurrencyBasedStrategy` | Uses a fixed preference order per currency (TRY: QuickPay, EasyWallet, GlobalCard; USD: GlobalCard; EUR: GlobalCard, EasyWallet). |
| `RoundRobinStrategy` | Starts from the next provider on every call to spread the load. |
| `PreferredProviderStrategy` | Puts the provider chosen by the user first; the others remain as fallbacks. |

**Shared steps with Template Method.** Every strategy must drop the providers that do not support the payment's currency and must not modify the input list. Instead of repeating this in four classes, the abstract class `AbstractSelectionStrategy` implements `rank(...)` as a `final` template method: it filters the providers, then calls the hook `order(...)`, which is the only method each concrete strategy writes. A new strategy cannot forget the currency filter.

```java
public abstract class AbstractSelectionStrategy implements ProviderSelectionStrategy {
    public final List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers) {
        List<PaymentProvider> candidates = /* providers that support request.getCurrency() */;
        return candidates.isEmpty() ? candidates : order(request, candidates);
    }
    protected abstract List<PaymentProvider> order(PaymentRequest request, List<PaymentProvider> candidates);
}
```

Strategies identify a provider by its type (`getType() == ProviderType.QUICKPAY`), not by its display name, so renaming a provider in the output cannot silently break the ordering.

**Design decision: the strategy returns an ordered list, not a single provider.** This keeps a clear separation of responsibilities:

- The **strategy** answers *"in which order should providers be tried?"*
- The **gateway** answers *"when do we move to the next one?"* It fails over only on `FAILED` (technical error), and stops on `SUCCESS`, `DECLINED` or `BLOCKED`.

If the strategy returned only one provider, the failover logic would have to be repeated inside every strategy.

In the demo, scenario 3 shows the same 1,000 TRY payment going to EasyWallet under `LowestFeeStrategy` and to QuickPay after switching to `CurrencyBasedStrategy`, without any change in the gateway. Scenario 12 shows `RoundRobinStrategy` sending three payments to three different providers.

#### 4.5.3 Trade-offs

**Alternatives considered**

| Alternative | Why it was not chosen |
|---|---|
| `switch` on a mode field inside `PaymentGateway` | Violates the Open/Closed Principle: every new rule changes the gateway. The gateway would mix two responsibilities (selecting and executing). Each rule could not be unit-tested on its own. |
| A fixed provider read from configuration | Simple, but the provider cannot be changed at runtime and there is no automatic fallback order. |
| Strategy returning a single provider | Failover would have to be implemented in every strategy (see 4.5.2). |

**Why Strategy was preferred**

- New selection rules are added as new classes; `PaymentGateway` does not change (Open/Closed Principle).
- Each algorithm is small and tested in isolation (`StrategyTest` uses stub providers).
- The algorithm can be swapped at runtime from the CLI.

**Costs**

- One extra class per algorithm (four classes, the interface and the abstract base class).
- The client (the CLI) has to know the concrete strategies in order to offer them to the user.
- `RoundRobinStrategy` keeps internal state (a counter), so the same instance must not be shared where an independent rotation is expected, and it is not thread-safe. The CLI is single-threaded, so this is acceptable for this project.

#### 4.5.4 Sequence Diagram

![Strategy sequence diagram](diagrams/seq-strategy.png)

The diagram shows (1) a payment where `LowestFeeStrategy` puts EasyWallet first, EasyWallet fails and the gateway fails over to QuickPay with the same request; (2) the strategy being replaced at runtime with `setStrategy`; and (3) the same payment ranked differently by `CurrencyBasedStrategy`.

## 5. Pattern Mapping Table

| Pattern | Problem it solves | Participant roles → Classes |
|---|---|---|
| Adapter | Provider APIs that do not match each other | Target → `PaymentProvider` · Adapter → `QuickPayAdapter`, `GlobalCardAdapter`, `EasyWalletAdapter` · Adaptee → `QuickPayApi`, `GlobalCardApi`, `EasyWalletApi` · Client → `PaymentGateway` (through the decorator chain; the class that calls the adapter directly is `RetryDecorator`) |
| Factory Method | Setup code and settings spread around the program; every new provider would change the same creation code | Creator → `ProviderCreator` · ConcreteCreator → `QuickPayCreator`, `GlobalCardCreator`, `EasyWalletCreator` · Product → `PaymentProvider` · ConcreteProduct → `QuickPayAdapter`, `GlobalCardAdapter`, `EasyWalletAdapter` · Client → `ProviderFactory` (used by `SystemAssembler`) |
| Decorator | Logging, fraud check and retry needed around every provider, in a fixed order, without changing the adapters or the gateway | Component → `PaymentProvider` · ConcreteComponent → `QuickPayAdapter`, `GlobalCardAdapter`, `EasyWalletAdapter` · Decorator → `PaymentProviderDecorator` · ConcreteDecorator → `LoggingDecorator`, `FraudCheckDecorator`, `RetryDecorator` · Client → `PaymentGateway` |
| Proxy (protection proxy) | Unregistered customers and daily limit violations must be stopped once per payment, before the gateway does any work | Subject → `PaymentService` · RealSubject → `PaymentGateway` · Proxy → `AccessControlProxy` (uses `CustomerRegistry`) · Client → `PaymentCli`, `DemoScenarios` |
| Strategy | Changing the provider selection algorithm at runtime | Strategy → `ProviderSelectionStrategy` · ConcreteStrategy → `LowestFeeStrategy`, `CurrencyBasedStrategy`, `RoundRobinStrategy`, `PreferredProviderStrategy` · Context → `PaymentGateway` · Client → `PaymentCli` |
| Template Method (supporting) | The same steps repeated in every adapter (currency check, getters) and in every strategy (currency filter) | AbstractClass → `AbstractProviderAdapter` (template method `pay`, hook `doPay`), `AbstractSelectionStrategy` (template method `rank`, hook `order`) · ConcreteClass → the three adapters and the four strategies |


## 6. Class Diagram

The diagram shows the whole system grouped by package. Each class is labelled with its pattern role (for example `<<Strategy: Context>>`). The main relationships are:

- **cli → gateway:** `PaymentCli` sends payments through `PaymentService` (the proxy) and uses `GatewayAdmin` only for management, so it cannot reach `process(...)` on the gateway directly.
- **proxy:** `AccessControlProxy` and `PaymentGateway` both implement `PaymentService`; the proxy holds the gateway and uses `CustomerRegistry`.
- **strategy:** `PaymentGateway` holds one `ProviderSelectionStrategy`. The four strategies extend `AbstractSelectionStrategy` (Template Method).
- **decorator:** `PaymentProviderDecorator` implements `PaymentProvider` and holds another `PaymentProvider`; the three concrete decorators extend it, and every `FraudCheckDecorator` shares one `FraudRules`.
- **provider:** the three adapters extend `AbstractProviderAdapter` and each holds its simulated API (Adaptee). `ProviderFactory` uses one `ProviderCreator` per provider (Factory Method) and keeps each API's `SimulationControl` for the demo.
- **SystemAssembler** creates and wires everything (composition root). Model classes (`PaymentRequest`, `PaymentResult`, `CurrencyCode`, `PaymentStatus`) are used by all packages; their arrows are omitted for readability.

The PlantUML source of every diagram is in `docs/diagrams/*.puml`. A vector version of this diagram (`class-diagram.svg`) can be zoomed without losing detail.

![Class diagram](diagrams/class-diagram.png)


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

## 10. Known Limitations and Future Work

These are deliberate limits of a simulation built for a course project. Each one is noted together with what a production system would do.

- **Single-threaded.** `FraudRules`, `CustomerRegistry`, `RoundRobinStrategy`, `TransactionHistory` and the simulated APIs are not thread-safe, and the proxy checks the daily limit and records spending in two separate steps. A server would need concurrent collections and an atomic "reserve, then confirm or release" step.
- **In-memory state.** History, fraud counters and daily totals are lost when the program stops; a real system would use a database.
- **Fraud check at provider level.** As explained in 4.3.3, fraud is about the payment, not the provider. Moving it to a `PaymentService` decorator between the proxy and the gateway would run it exactly once per payment and remove the `paymentID` memory.
- **Console output inside domain classes.** Adapters, decorators, the proxy and the gateway print their `[TAG]` lines directly to `System.out`. This keeps the demo easy to follow, but an injected logger would make the output testable and replaceable.
- **Simulated providers and fixed exchange rates.** There is no network delay, no back-off between retries and no idempotency key; exchange rates are constants in `CurrencyCode`. A real system would use the provider's idempotency key (our `paymentID` could serve this role), wait between retries, and read rates from a rate service.
- **Simple identity.** A customer is "registered" if its ID is in a list; there are no passwords or tokens.

