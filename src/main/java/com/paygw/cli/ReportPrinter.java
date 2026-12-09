package com.paygw.cli;

import com.paygw.gateway.TransactionHistory;

import java.util.List;

/**
 * Formats the transaction history and the per-provider report as text tables.
 * Presentation lives in the CLI layer; {@link TransactionHistory} only returns data.
 */
final class ReportPrinter {

    static final String EMPTY = "No transactions yet.";

    private ReportPrinter() {
    }

    static String report(List<TransactionHistory.ProviderStats> stats) {
        if (stats.isEmpty()) {
            return EMPTY;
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

    static String history(List<TransactionHistory.Entry> entries) {
        if (entries.isEmpty()) {
            return EMPTY;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-10s %-8s %12s %-4s %-11s %-9s%n",
                "Payment", "Customer", "Amount", "Cur", "Provider", "Status"));
        for (TransactionHistory.Entry e : entries) {
            sb.append(String.format("%-10s %-8s %12s %-4s %-11s %-9s%n",
                    e.paymentID().substring(0, Math.min(8, e.paymentID().length())), e.customerID(),
                    e.amount(), e.currency(), e.providerName(), e.status()));
        }
        return sb.toString();
    }
}
