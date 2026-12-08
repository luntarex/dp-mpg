package com.paygw.cli;

import com.paygw.gateway.TransactionHistory;
import java.util.List;

/**
 * Formats {@link TransactionHistory} data as text tables for the console.
 * Kept out of {@code TransactionHistory} itself, so the domain class only
 * collects and aggregates data; presentation stays in the CLI layer.
 */
public final class ReportPrinter {

    private ReportPrinter() {
    }

    /** The per-provider report, as a text table. */
    public static String formatReport(List<TransactionHistory.ProviderStats> stats) {
        if (stats.isEmpty()) {
            return "No transactions yet.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-12s %8s %9s %8s %8s %15s %12s%n",
                "Provider", "Attempts", "Successes", "Rate %", "Blocked", "Total (TRY)", "Fee (TRY)"));
        for (TransactionHistory.ProviderStats s : stats) {
            sb.append(String.format("%-12s %8d %9d %8s %8d %15s %12s%n",
                    s.providerName(), s.attempts(), s.successes(), s.successRatePercent(),
                    s.blockedByFraud(), s.totalAmountTRY(), s.totalFeeTRY()));
        }
        return sb.toString();
    }

    /** The raw transaction history, as a text table. */
    public static String formatHistory(List<TransactionHistory.Entry> entries) {
        if (entries.isEmpty()) {
            return "No transactions yet.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-10s %-8s %12s %-4s %-11s %-9s%n",
                "Payment", "Customer", "Amount", "Cur", "Provider", "Status"));
        for (TransactionHistory.Entry e : entries) {
            sb.append(String.format("%-10s %-8s %12s %-4s %-11s %-9s%n",
                    e.paymentID().substring(0, 8), e.customerID(), e.amount(), e.currency(),
                    e.providerName(), e.status()));
        }
        return sb.toString();
    }
}
