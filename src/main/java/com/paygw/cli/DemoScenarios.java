package com.paygw.cli;

import com.paygw.gateway.SystemAssembler;
import com.paygw.gateway.SystemAssembler.AppSystem;
import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.SimulationControl;
import com.paygw.strategy.CurrencyBasedStrategy;
import com.paygw.strategy.LowestFeeStrategy;
import com.paygw.strategy.ProviderSelectionStrategy;
import com.paygw.strategy.RoundRobinStrategy;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ready-made, repeatable scenarios for the video demo (plan, section 5 step 4).
 * <p>
 * Every DemoScenarios object builds its <b>own fresh system</b>, so fraud counters,
 * daily limits and history start from zero each time demo mode is opened.
 * Customers are separated per scenario, so scenarios can run in any order.
 */
public class DemoScenarios {

    public static final int SCENARIO_COUNT = 12;

    static final String NORMAL_CARD = "4111111111111111";
    static final String BLACKLISTED_CARD = "4000000000000002";

    private final AppSystem system;
    private final PrintStream out;

    public DemoScenarios(Clock clock, PrintStream out) {
        this.system = SystemAssembler.build(clock);
        this.out = out;
    }

    /** Interactive menu used by the CLI. */
    void runInteractive(ConsoleIO io) {
        out.println();
        out.println("=== DEMO MODE (fresh system: counters, limits and history are reset) ===");
        while (true) {
            out.println();
            out.println("Scenarios: 1-" + SCENARIO_COUNT + " | A = all | R = report | L = list | 0 = back");
            String choice = io.ask("Demo> ");
            if (choice == null || choice.equals("0")) {
                return;
            }
            switch (choice.toUpperCase(Locale.ROOT)) {
                case "A" -> runAll();
                case "R" -> out.println(report());
                case "L" -> printList();
                default -> {
                    try {
                        run(Integer.parseInt(choice));
                    } catch (IllegalArgumentException e) {   // also covers NumberFormatException
                        out.println("Unknown choice: " + choice);
                    }
                }
            }
        }
    }

    public void runAll() {
        for (int i = 1; i <= SCENARIO_COUNT; i++) {
            run(i);
        }
    }

    public String report() {
        return "=== REPORT (demo mode) ===" + System.lineSeparator()
                + system.getGateway().getHistory().formatReport();
    }

    /** Runs one scenario and returns the results of its payments, in order. */
    public List<PaymentResult> run(int number) {
        List<PaymentResult> results = new ArrayList<>();
        switch (number) {
            case 1 -> {
                header(1, "Lowest fee picks the cheapest provider", "EasyWallet -> SUCCESS");
                use(new LowestFeeStrategy());
                results.add(pay("c1", "1000", CurrencyCode.TRY, NORMAL_CARD));
            }
            case 2 -> {
                header(2, "USD payment, amount converted to cents", "GlobalCard -> SUCCESS (only provider with USD)");
                use(new LowestFeeStrategy());
                results.add(pay("c1", "100", CurrencyCode.USD, NORMAL_CARD));
            }
            case 3 -> {
                header(3, "Strategy changed at runtime", "QuickPay -> SUCCESS (different provider for the same payment)");
                use(new CurrencyBasedStrategy());
                results.add(pay("c1", "1000", CurrencyCode.TRY, NORMAL_CARD));
            }
            case 4 -> {
                header(4, "Retry: GlobalCard fails twice, then works", "GlobalCard FAILED, FAILED, SUCCESS");
                use(new LowestFeeStrategy());
                SimulationControl globalCard = control(ProviderType.GLOBALCARD);
                globalCard.forceNextFailures(2);
                try {
                    results.add(pay("c2", "50", CurrencyCode.USD, NORMAL_CARD));
                } finally {
                    globalCard.forceNextFailures(0);
                }
            }
            case 5 -> {
                header(5, "Failover: EasyWallet is down", "EasyWallet 3x FAILED -> failover -> QuickPay SUCCESS");
                use(new LowestFeeStrategy());
                SimulationControl easyWallet = control(ProviderType.EASYWALLET);
                easyWallet.setOnline(false);
                try {
                    results.add(pay("c2", "1000", CurrencyCode.TRY, NORMAL_CARD));
                } finally {
                    easyWallet.setOnline(true);
                }
            }
            case 6 -> {
                header(6, "DECLINED is final: no failover", "QuickPay -> DECLINED (over 5,000 TRY), no other provider tried");
                use(new CurrencyBasedStrategy());
                results.add(pay("c2", "6000", CurrencyCode.TRY, NORMAL_CARD));
            }
            case 7 -> {
                header(7, "Fraud: single transaction limit", "FRAUD -> BLOCKED (over 20,000 TRY)");
                use(new LowestFeeStrategy());
                results.add(pay("c3", "25000", CurrencyCode.TRY, NORMAL_CARD));
            }
            case 8 -> {
                header(8, "Fraud: blacklisted card", "FRAUD -> BLOCKED");
                use(new LowestFeeStrategy());
                results.add(pay("c3", "100", CurrencyCode.TRY, BLACKLISTED_CARD));
            }
            case 9 -> {
                header(9, "Fraud: velocity rule", "first 3 SUCCESS, 4th BLOCKED (4 payments within 60 s)");
                use(new LowestFeeStrategy());
                for (int i = 0; i < 4; i++) {
                    results.add(pay("c4", "100", CurrencyCode.TRY, NORMAL_CARD));
                }
            }
            case 10 -> {
                header(10, "Proxy: daily limit", "15,000 + 15,000 SUCCESS, then 1,000 BLOCKED by proxy (limit 30,000 TRY)");
                use(new LowestFeeStrategy());
                results.add(pay("c5", "15000", CurrencyCode.TRY, NORMAL_CARD));
                results.add(pay("c5", "15000", CurrencyCode.TRY, NORMAL_CARD));
                results.add(pay("c5", "1000", CurrencyCode.TRY, NORMAL_CARD));
            }
            case 11 -> {
                header(11, "Proxy: unregistered customer", "PROXY -> BLOCKED, gateway is never reached");
                use(new LowestFeeStrategy());
                results.add(pay("c9", "100", CurrencyCode.TRY, NORMAL_CARD));
            }
            case 12 -> {
                header(12, "Round robin spreads the load", "QuickPay, GlobalCard, EasyWallet (one payment each)");
                use(new RoundRobinStrategy());   // new instance: rotation starts from the first provider
                for (int i = 0; i < 3; i++) {
                    results.add(pay("c6", "100", CurrencyCode.TRY, NORMAL_CARD));
                }
            }
            default -> throw new IllegalArgumentException("No scenario " + number);
        }
        return results;
    }

    public AppSystem getSystem() {
        return system;
    }

    // ---------- helpers ----------

    private void printList() {
        String[] titles = {
                "Lowest fee (TRY)", "USD payment", "Strategy change", "Retry", "Failover", "DECLINED, no failover",
                "Fraud: amount limit", "Fraud: blacklist", "Fraud: velocity", "Proxy: daily limit",
                "Proxy: unregistered", "Round robin"};
        for (int i = 0; i < titles.length; i++) {
            out.printf("%2d) %s%n", i + 1, titles[i]);
        }
    }

    private void header(int number, String title, String expected) {
        out.println();
        out.println("---------------------------------------------------------------");
        out.println("Scenario " + number + ": " + title);
        out.println("Expected: " + expected);
        out.println("---------------------------------------------------------------");
    }

    private void use(ProviderSelectionStrategy strategy) {
        system.getGateway().setStrategy(strategy);
    }

    private SimulationControl control(ProviderType type) {
        return system.getFactory().getControl(type);
    }

    private PaymentResult pay(String customer, String amount, CurrencyCode currency, String card) {
        PaymentRequest request = new PaymentRequest(customer, new BigDecimal(amount), currency, card);
        out.println(">> pay " + amount + " " + currency + " (customer " + customer + ")");
        PaymentResult result = system.getService().process(request);   // always through the proxy
        out.println(ResultPrinter.format(result));
        return result;
    }
}
