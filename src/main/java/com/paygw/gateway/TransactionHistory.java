package com.paygw.gateway;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps every provider attempt made by {@link PaymentGateway} and builds a
 * per-provider report.
 * <p>
 * One entry = one provider attempt. Retries happen inside the provider's
 * decorator chain, so a provider that needed 3 retries still produces one
 * entry (its final result). A failover produces one entry per provider tried.
 * Payments blocked by the proxy never reach the gateway, so they are not here.
 */
public class TransactionHistory {

    /** A single provider attempt. */
    public record Entry(Instant time,
                        String paymentID,
                        String customerID,
                        BigDecimal amount,
                        CurrencyCode currency,
                        BigDecimal amountInTRY,
                        String providerName,
                        BigDecimal feeRate,
                        PaymentStatus status,
                        String message) {
    }

    /** Report line for one provider. All money values are in TRY. */
    public record ProviderStats(String providerName,
                                int attempts,
                                int successes,
                                int blockedByFraud,
                                BigDecimal totalAmountTRY,
                                BigDecimal totalFeeTRY) {

        /**
         * Success rate in percent. Fraud blocks are not counted as attempts,
         * because they are not the provider's fault.
         */
        public BigDecimal successRatePercent() {
            if (attempts == 0) {
                return BigDecimal.ZERO;
            }
            return BigDecimal.valueOf(successes * 100L)
                    .divide(BigDecimal.valueOf(attempts), 1, RoundingMode.HALF_UP);
        }
    }

    private final Clock clock;
    private final List<Entry> entries = new ArrayList<>();

    public TransactionHistory(Clock clock) {
        this.clock = clock;
    }

    /** Records one attempt of {@code provider} for {@code request}. */
    public void record(PaymentRequest request, PaymentProvider provider, PaymentResult result) {
        entries.add(new Entry(
                clock.instant(),
                request.getPaymentID(),
                request.getCustomerID(),
                request.getAmount(),
                request.getCurrency(),
                request.getAmountInTRY(),
                provider.getName(),
                provider.getFeeRate(),
                result.getStatus(),
                result.getMessage()));
    }

    public List<Entry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /** Statistics per provider, in the order providers first appeared. */
    public List<ProviderStats> report() {
        Map<String, List<Entry>> byProvider = new LinkedHashMap<>();
        for (Entry e : entries) {
            byProvider.computeIfAbsent(e.providerName(), k -> new ArrayList<>()).add(e);
        }

        List<ProviderStats> stats = new ArrayList<>();
        for (Map.Entry<String, List<Entry>> group : byProvider.entrySet()) {
            int attempts = 0;
            int successes = 0;
            int blocked = 0;
            BigDecimal totalAmount = BigDecimal.ZERO;
            BigDecimal totalFee = BigDecimal.ZERO;

            for (Entry e : group.getValue()) {
                if (e.status() == PaymentStatus.BLOCKED) {
                    blocked++;
                    continue;
                }
                attempts++;
                if (e.status() == PaymentStatus.SUCCESS) {
                    successes++;
                    totalAmount = totalAmount.add(e.amountInTRY());
                    totalFee = totalFee.add(e.amountInTRY().multiply(e.feeRate()));
                }
            }
            stats.add(new ProviderStats(group.getKey(), attempts, successes, blocked,
                    totalAmount.setScale(2, RoundingMode.HALF_UP),
                    totalFee.setScale(2, RoundingMode.HALF_UP)));
        }
        return stats;
    }

    /** The report as a text table for the CLI. */
    public String formatReport() {
        List<ProviderStats> stats = report();
        if (stats.isEmpty()) {
            return "No transactions yet.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-12s %8s %9s %8s %8s %15s %12s%n",
                "Provider", "Attempts", "Successes", "Rate %", "Blocked", "Total (TRY)", "Fee (TRY)"));
        for (ProviderStats s : stats) {
            sb.append(String.format("%-12s %8d %9d %8s %8d %15s %12s%n",
                    s.providerName(), s.attempts(), s.successes(), s.successRatePercent(),
                    s.blockedByFraud(), s.totalAmountTRY(), s.totalFeeTRY()));
        }
        return sb.toString();
    }
}
