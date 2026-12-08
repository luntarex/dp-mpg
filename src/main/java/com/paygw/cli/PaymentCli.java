package com.paygw.cli;

import com.paygw.gateway.SystemAssembler.AppSystem;
import com.paygw.gateway.TransactionHistory;
import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.SimulationControl;
import com.paygw.strategy.CurrencyBasedStrategy;
import com.paygw.strategy.LowestFeeStrategy;
import com.paygw.strategy.PreferredProviderStrategy;
import com.paygw.strategy.ProviderSelectionStrategy;
import com.paygw.strategy.RoundRobinStrategy;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Command-line interface. Payments always go through {@code system.getService()} (the proxy);
 * the gateway is used directly only for management (strategy, history, report).
 */
public class PaymentCli {

    private final AppSystem system;
    private final Clock clock;
    private final ConsoleIO io;
    private final PrintStream out;

    public PaymentCli(AppSystem system, Clock clock, Scanner in, PrintStream out) {
        this.system = system;
        this.clock = clock;
        this.io = new ConsoleIO(in, out);
        this.out = out;
    }

    public void run() {
        out.println("=== Multi-Provider Payment Gateway ===");
        out.println("All providers are simulated. No real payment APIs are used.");
        while (true) {
            printMenu();
            String choice = io.ask("> ");
            if (choice == null || choice.equals("0")) {
                out.println("Bye!");
                return;
            }
            try {
                switch (choice) {
                    case "1" -> makePayment();
                    case "2" -> changeStrategy();
                    case "3" -> toggleProvider();
                    case "4" -> showHistory();
                    case "5" -> out.println(ReportPrinter.formatReport(system.getAdmin().getHistory().report()));
                    case "6" -> new DemoScenarios(clock, out).runInteractive(io);
                    default -> out.println("Unknown option: " + choice);
                }
            } catch (IllegalArgumentException e) {
                out.println("Invalid input: " + e.getMessage());
            } catch (RuntimeException e) {
                // a bug must not crash the program during the demo
                out.println("Unexpected error: " + e);
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println("Current strategy: " + system.getAdmin().getStrategy().getName());
        out.println("1) Make a payment");
        out.println("2) Change strategy");
        out.println("3) Turn a provider on/off (simulation)");
        out.println("4) Transaction history");
        out.println("5) Report");
        out.println("6) Demo mode");
        out.println("0) Exit");
    }

    private void makePayment() {
        String customer = io.ask("Customer ID (e.g. c1): ");
        if (customer == null) {
            return;
        }
        String amountText = io.ask("Amount: ");
        if (amountText == null) {
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText.replace(',', '.'));
        } catch (NumberFormatException e) {
            out.println("Invalid amount: " + amountText);
            return;
        }
        String currencyText = io.ask("Currency (TRY/USD/EUR) [TRY]: ");
        if (currencyText == null) {
            return;
        }
        CurrencyCode currency;
        try {
            currency = currencyText.isEmpty()
                    ? CurrencyCode.TRY
                    : CurrencyCode.valueOf(currencyText.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            out.println("Unknown currency: " + currencyText);
            return;
        }
        String card = io.ask("Card number [" + DemoScenarios.NORMAL_CARD + "]: ");
        if (card == null) {
            return;
        }
        if (card.isEmpty()) {
            card = DemoScenarios.NORMAL_CARD;
        }

        // the constructor validates the input (positive amount, no nulls)
        PaymentRequest request = new PaymentRequest(customer, amount, currency, card);
        PaymentResult result = system.getService().process(request);
        out.println(ResultPrinter.format(result));
    }

    private void changeStrategy() {
        out.println("1) Lowest Fee");
        out.println("2) Currency Based");
        out.println("3) Round Robin");
        out.println("4) Preferred Provider");
        int choice = io.askInt("Strategy: ", 1, 4);
        ProviderSelectionStrategy strategy = switch (choice) {
            case 1 -> new LowestFeeStrategy();
            case 2 -> new CurrencyBasedStrategy();
            case 3 -> new RoundRobinStrategy();
            case 4 -> {
                ProviderType type = askProvider();
                yield type == null ? null : new PreferredProviderStrategy(type);
            }
            default -> null;   // input closed
        };
        if (strategy != null) {
            system.getAdmin().setStrategy(strategy);
        }
    }

    private void toggleProvider() {
        ProviderType type = askProvider();
        if (type == null) {
            return;
        }
        SimulationControl control = system.getFactory().getControl(type);
        boolean newState = !control.isOnline();
        control.setOnline(newState);
        out.println(type.getDisplayName() + " is now " + (newState ? "ONLINE" : "OFFLINE"));
    }

    private ProviderType askProvider() {
        ProviderType[] types = ProviderType.values();
        for (int i = 0; i < types.length; i++) {
            boolean isOnline = system.getFactory().getControl(types[i]).isOnline();
            out.printf("%d) %s [%s]%n", i + 1, types[i].getDisplayName(), isOnline ? "online" : "offline");
        }
        int choice = io.askInt("Provider: ", 1, types.length);
        return choice == -1 ? null : types[choice - 1];
    }

    private void showHistory() {
        List<TransactionHistory.Entry> entries = system.getAdmin().getHistory().getEntries();
        if (entries.isEmpty()) {
            out.println("No transactions yet.");
            return;
        }
        out.print(ReportPrinter.formatHistory(entries));
    }
}
