package com.paygw.decorator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.testutil.MutableClock;
import com.paygw.testutil.StubProvider;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FraudCheckDecoratorTest {

    private MutableClock clock;
    private FraudRules fraudRules;

    @BeforeEach
    void setUp() {
        clock = MutableClock.startingAt(Instant.parse("2026-01-01T10:00:00Z"));
        fraudRules = new FraudRules(clock);
    }

    @Test
    void blocksWhenSingleTransactionLimitExceeded() {
        StubProvider stub = new StubProvider("QuickPay");
        FraudCheckDecorator decorator = new FraudCheckDecorator(stub, fraudRules);
        PaymentRequest request = new PaymentRequest("c1", new BigDecimal("25000"), CurrencyCode.TRY, "4111111111111111");

        PaymentResult result = decorator.pay(request);

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertEquals(0, stub.getCallCount());
    }

    @Test
    void blocksWhenCardIsBlacklisted() {
        StubProvider stub = new StubProvider("QuickPay");
        FraudCheckDecorator decorator = new FraudCheckDecorator(stub, fraudRules);
        PaymentRequest request = new PaymentRequest("c1", new BigDecimal("100"), CurrencyCode.TRY, "4000000000000002");

        PaymentResult result = decorator.pay(request);

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertEquals(0, stub.getCallCount());
    }

    @Test
    void blocksFourthPaymentFromSameCustomerWithinWindow() {
        StubProvider stub = new StubProvider("QuickPay");
        FraudCheckDecorator decorator = new FraudCheckDecorator(stub, fraudRules);

        for (int i = 0; i < 3; i++) {
            PaymentRequest request = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
            assertEquals(PaymentStatus.SUCCESS, decorator.pay(request).getStatus());
        }

        PaymentRequest fourth = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
        PaymentResult result = decorator.pay(fourth);

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertEquals(3, stub.getCallCount());
    }

    @Test
    void sameRequestAcrossTwoChainsCountsOnceTowardsVelocity() {
        StubProvider stubA = new StubProvider("EasyWallet").defaultStatus(PaymentStatus.FAILED);
        StubProvider stubB = new StubProvider("QuickPay");
        FraudCheckDecorator decoratorA = new FraudCheckDecorator(stubA, fraudRules);
        FraudCheckDecorator decoratorB = new FraudCheckDecorator(stubB, fraudRules);

        // Two prior, unrelated payments already counted for this customer.
        for (int i = 0; i < 2; i++) {
            PaymentRequest request = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
            decoratorB.pay(request);
        }

        // 3rd payment: technical failure on chain A, gateway fails over to chain B with the SAME paymentID.
        PaymentRequest failoverRequest = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
        PaymentResult firstAttempt = decoratorA.pay(failoverRequest);
        assertEquals(PaymentStatus.FAILED, firstAttempt.getStatus());

        PaymentResult secondAttempt = decoratorB.pay(failoverRequest);

        // The retried attempt must not be double-counted, so it still goes through to the provider.
        assertEquals(PaymentStatus.SUCCESS, secondAttempt.getStatus());
        assertEquals(1, stubA.getCallCount());
        assertEquals(3, stubB.getCallCount()); // 2 prior + this failover attempt

        // A genuinely new 4th distinct payment must now be blocked, proving the counter sits at 3, not 4.
        PaymentRequest fourth = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
        assertEquals(PaymentStatus.BLOCKED, decoratorB.pay(fourth).getStatus());
    }

    @Test
    void velocityCounterResetsAfter61Seconds() {
        StubProvider stub = new StubProvider("QuickPay");
        FraudCheckDecorator decorator = new FraudCheckDecorator(stub, fraudRules);

        for (int i = 0; i < 3; i++) {
            PaymentRequest request = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
            decorator.pay(request);
        }

        clock.advance(Duration.ofSeconds(61));

        PaymentRequest afterWindow = new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");
        PaymentResult result = decorator.pay(afterWindow);

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
    }

    @Test
    void blockedResultNamesNoProvider() {
        StubProvider stub = new StubProvider("EasyWallet");
        FraudCheckDecorator decorator = new FraudCheckDecorator(stub, fraudRules);

        PaymentResult result = decorator.pay(
                new PaymentRequest("c3", new BigDecimal("100"), CurrencyCode.TRY, "4000000000000002"));

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertNull(result.getProviderName(), "the provider never saw the request");
    }

    @Test
    void customRuleSettingsAreUsed() {
        FraudRules custom = new FraudRules(new BigDecimal("500"), Set.of("1111"), Duration.ofSeconds(60), 3, clock);
        FraudCheckDecorator decorator = new FraudCheckDecorator(new StubProvider("QuickPay"), custom);

        assertEquals(PaymentStatus.BLOCKED, decorator.pay(
                new PaymentRequest("c1", new BigDecimal("600"), CurrencyCode.TRY, "4111111111111111")).getStatus());
        assertEquals(PaymentStatus.BLOCKED, decorator.pay(
                new PaymentRequest("c1", new BigDecimal("100"), CurrencyCode.TRY, "1111")).getStatus());
        assertEquals(PaymentStatus.SUCCESS, decorator.pay(
                new PaymentRequest("c1", new BigDecimal("100"), CurrencyCode.TRY, "4000000000000002")).getStatus());
    }

    @Test
    void blockedVelocityAttemptsAlsoCountInTheWindow() {
        FraudCheckDecorator decorator = new FraudCheckDecorator(new StubProvider("QuickPay"), fraudRules);
        for (int i = 0; i < 3; i++) {
            decorator.pay(new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111"));
        }
        clock.advance(Duration.ofSeconds(50));
        for (int i = 0; i < 2; i++) {   // blocked, but still recorded at t+50
            assertEquals(PaymentStatus.BLOCKED, decorator.pay(
                    new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111")).getStatus());
        }

        clock.advance(Duration.ofSeconds(11));   // t+61: the first three leave the window, the two blocked ones stay

        assertEquals(PaymentStatus.SUCCESS, decorator.pay(
                new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111")).getStatus());
        assertEquals(PaymentStatus.BLOCKED, decorator.pay(
                new PaymentRequest("c4", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111")).getStatus());
    }
}
