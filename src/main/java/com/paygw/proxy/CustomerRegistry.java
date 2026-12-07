package com.paygw.proxy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class CustomerRegistry {

    private static final Set<String> REGISTERED_CUSTOMERS = Set.of("c1", "c2", "c3", "c4", "c5", "c6");
    private static final BigDecimal DAILY_LIMIT_TRY = new BigDecimal("30000");

    private final Clock clock;
    private final Map<String, LocalDate> lastResetDate = new HashMap<>();
    private final Map<String, BigDecimal> dailySpendingTry = new HashMap<>();

    public CustomerRegistry(Clock clock) {
        this.clock = clock;
    }

    public boolean isRegistered(String customerID) {
        return REGISTERED_CUSTOMERS.contains(customerID);
    }

    public boolean canSpend(String customerID, BigDecimal amountTry) {
        resetIfNewDay(customerID);
        return dailySpendingTry.get(customerID).add(amountTry).compareTo(DAILY_LIMIT_TRY) <= 0;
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
