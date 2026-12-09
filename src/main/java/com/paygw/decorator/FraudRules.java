package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The fraud rules used by {@code FraudCheckDecorator}: a single transaction limit,
 * a card blacklist and a velocity rule (at most N payments per customer within a window).
 * <p>
 * Shared across every provider chain's {@code FraudCheckDecorator}: one
 * instance, so the velocity counter is not split per provider.
 * Not thread-safe (the CLI is single-threaded).
 */
public class FraudRules {

    /** The project's default rule settings. */
    public static final BigDecimal DEFAULT_SINGLE_TRANSACTION_LIMIT_TRY = new BigDecimal("20000");
    public static final Set<String> DEFAULT_BLACKLISTED_CARDS = Set.of("4000000000000002");
    public static final Duration DEFAULT_VELOCITY_WINDOW = Duration.ofSeconds(60);
    public static final int DEFAULT_VELOCITY_MAX_PAYMENTS = 3;

    private final BigDecimal singleTransactionLimitTry;
    private final Set<String> blacklistedCards;
    private final Duration velocityWindow;
    private final int velocityMaxPayments;
    private final Clock clock;
    private final Map<String, Deque<Instant>> customerTimestamps = new HashMap<>();
    /** paymentID -> when it was counted; entries outside the velocity window are purged on every check. */
    private final Map<String, Instant> countedPaymentIds = new HashMap<>();

    public FraudRules(Clock clock) {
        this(DEFAULT_SINGLE_TRANSACTION_LIMIT_TRY, DEFAULT_BLACKLISTED_CARDS,
                DEFAULT_VELOCITY_WINDOW, DEFAULT_VELOCITY_MAX_PAYMENTS, clock);
    }

    /** Custom rule settings (useful in tests). */
    public FraudRules(BigDecimal singleTransactionLimitTry, Set<String> blacklistedCards,
                      Duration velocityWindow, int velocityMaxPayments, Clock clock) {
        this.singleTransactionLimitTry = Objects.requireNonNull(singleTransactionLimitTry, "singleTransactionLimitTry");
        this.blacklistedCards = Set.copyOf(blacklistedCards);
        this.velocityWindow = Objects.requireNonNull(velocityWindow, "velocityWindow");
        if (velocityMaxPayments < 1) {
            throw new IllegalArgumentException("velocityMaxPayments must be >= 1, was " + velocityMaxPayments);
        }
        this.velocityMaxPayments = velocityMaxPayments;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Returns the first rule the request breaks, or empty if it passes.
     * <p>
     * <b>Not a pure query:</b> a request that passes the amount and blacklist rules is
     * recorded for the velocity rule (once per paymentID, so a failover is counted once).
     * A request blocked by the velocity rule is recorded too, so a customer who keeps
     * trying stays blocked until older payments leave the window.
     */
    public Optional<String> check(PaymentRequest request) {
        if (request.getAmountInTRY().compareTo(singleTransactionLimitTry) > 0) {
            return Optional.of("single transaction limit exceeded");
        }
        if (blacklistedCards.contains(request.getCardNumber())) {
            return Optional.of("blacklisted card");
        }
        return checkVelocity(request);
    }

    private Optional<String> checkVelocity(PaymentRequest request) {
        String customerID = request.getCustomerID();
        Deque<Instant> timestamps = customerTimestamps.computeIfAbsent(customerID, id -> new ArrayDeque<>());
        Instant now = clock.instant();
        Instant windowStart = now.minus(velocityWindow);
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(windowStart)) {
            timestamps.pollFirst();
        }
        countedPaymentIds.values().removeIf(counted -> counted.isBefore(windowStart));

        if (countedPaymentIds.putIfAbsent(request.getPaymentID(), now) == null) {
            timestamps.addLast(now);
        }

        if (timestamps.size() > velocityMaxPayments) {
            return Optional.of("velocity limit (customer " + customerID + ")");
        }
        return Optional.empty();
    }
}
