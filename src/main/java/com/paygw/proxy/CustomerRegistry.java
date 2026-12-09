package com.paygw.proxy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Used by {@link AccessControlProxy}: knows which customers are registered and how
 * much each one has spent today, in TRY. The daily total resets when the date
 * (from the injected {@link Clock}) changes.
 * <p>
 * {@code canSpend} and {@code recordSpending} are separate calls (check, then act),
 * which is safe only because the CLI is single-threaded.
 */
public class CustomerRegistry {

    /** The project's default registered customers and daily limit. */
    public static final Set<String> DEFAULT_CUSTOMERS = Set.of("c1", "c2", "c3", "c4", "c5", "c6");
    public static final BigDecimal DEFAULT_DAILY_LIMIT_TRY = new BigDecimal("30000");

    private final Set<String> registeredCustomers;
    private final BigDecimal dailyLimitTry;
    private final Clock clock;
    private final Map<String, LocalDate> lastResetDate = new HashMap<>();
    private final Map<String, BigDecimal> dailySpendingTry = new HashMap<>();

    public CustomerRegistry(Clock clock) {
        this(DEFAULT_CUSTOMERS, DEFAULT_DAILY_LIMIT_TRY, clock);
    }

    /** Custom customer set and daily limit (useful in tests). */
    public CustomerRegistry(Set<String> registeredCustomers, BigDecimal dailyLimitTry, Clock clock) {
        this.registeredCustomers = Set.copyOf(registeredCustomers);
        this.dailyLimitTry = Objects.requireNonNull(dailyLimitTry, "dailyLimitTry");
        this.clock = clock;
    }

    public boolean isRegistered(String customerID) {
        return registeredCustomers.contains(customerID);
    }

    public boolean canSpend(String customerID, BigDecimal amountTry) {
        resetIfNewDay(customerID);
        return dailySpendingTry.get(customerID).add(amountTry).compareTo(dailyLimitTry) <= 0;
    }

    public void recordSpending(String customerID, BigDecimal amountTry) {
        resetIfNewDay(customerID);
        dailySpendingTry.merge(customerID, amountTry, BigDecimal::add);
    }

    private void resetIfNewDay(String customerID) {
        LocalDate today = LocalDate.now(clock);
        LocalDate last = lastResetDate.get(customerID);
        if (last == null || !last.equals(today)) {
            lastResetDate.put(customerID, today);
            dailySpendingTry.put(customerID, BigDecimal.ZERO);
        }
    }
}
