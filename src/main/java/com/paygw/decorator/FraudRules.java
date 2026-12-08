package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Shared across every provider chain's {@code FraudCheckDecorator}: one
 * instance, so the velocity counter is not split per provider.
 */
public class FraudRules {

    private static final BigDecimal SINGLE_TRANSACTION_LIMIT_TRY = new BigDecimal("20000");
    private static final Set<String> BLACKLISTED_CARDS = Set.of("4000000000000002");
    private static final long VELOCITY_WINDOW_SECONDS = 60;
    private static final int VELOCITY_MAX_PAYMENTS = 3;

    private final Clock clock;
    private final Map<String, Deque<Instant>> customerTimestamps = new HashMap<>();
    /** paymentID -> when it was counted; entries outside the velocity window are purged on every check. */
    private final Map<String, Instant> countedPaymentIds = new HashMap<>();

    public FraudRules(Clock clock) {
        this.clock = clock;
    }

    public Optional<String> check(PaymentRequest request) {
        if (request.getAmountInTRY().compareTo(SINGLE_TRANSACTION_LIMIT_TRY) > 0) {
            return Optional.of("single transaction limit exceeded");
        }
        if (BLACKLISTED_CARDS.contains(request.getCardNumber())) {
            return Optional.of("blacklisted card");
        }
        return checkVelocity(request);
    }

    private Optional<String> checkVelocity(PaymentRequest request) {
        String customerID = request.getCustomerID();
        Deque<Instant> timestamps = customerTimestamps.computeIfAbsent(customerID, id -> new ArrayDeque<>());
        Instant now = clock.instant();
        Instant windowStart = now.minusSeconds(VELOCITY_WINDOW_SECONDS);
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(windowStart)) {
            timestamps.pollFirst();
        }
        countedPaymentIds.values().removeIf(counted -> counted.isBefore(windowStart));

        if (countedPaymentIds.putIfAbsent(request.getPaymentID(), now) == null) {
            timestamps.addLast(now);
        }

        if (timestamps.size() > VELOCITY_MAX_PAYMENTS) {
            return Optional.of("velocity limit (customer " + customerID + ")");
        }
        return Optional.empty();
    }
}
