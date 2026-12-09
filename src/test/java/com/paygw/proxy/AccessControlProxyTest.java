package com.paygw.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.testutil.MutableClock;
import com.paygw.testutil.StubService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccessControlProxyTest {

    private MutableClock clock;
    private CustomerRegistry registry;
    private StubService stubService;
    private AccessControlProxy proxy;

    @BeforeEach
    void setUp() {
        clock = MutableClock.startingAt(Instant.parse("2026-01-01T10:00:00Z"));
        registry = new CustomerRegistry(clock);
        stubService = new StubService();
        proxy = new AccessControlProxy(stubService, registry);
    }

    @Test
    void blocksUnregisteredCustomerWithoutCallingReal() {
        PaymentRequest request = new PaymentRequest("c9", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");

        PaymentResult result = proxy.process(request);

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertEquals(0, stubService.getCallCount());
    }

    @Test
    void blocksWhenDailyLimitExceededWithoutCallingReal() {
        proxy.process(new PaymentRequest("c5", new BigDecimal("15000"), CurrencyCode.TRY, "4111111111111111"));
        proxy.process(new PaymentRequest("c5", new BigDecimal("15000"), CurrencyCode.TRY, "4111111111111111"));

        PaymentResult result = proxy.process(new PaymentRequest("c5", new BigDecimal("1000"), CurrencyCode.TRY, "4111111111111111"));

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertEquals(2, stubService.getCallCount());
    }

    @Test
    void forwardsCallForRegisteredCustomerUnderLimit() {
        PaymentRequest request = new PaymentRequest("c1", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");

        PaymentResult result = proxy.process(request);

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertEquals(1, stubService.getCallCount());
    }

    @Test
    void successIncreasesDailyTotal() {
        stubService.willReturn(PaymentStatus.SUCCESS);
        proxy.process(new PaymentRequest("c1", new BigDecimal("1000"), CurrencyCode.TRY, "4111111111111111"));

        assertFalse(registry.canSpend("c1", new BigDecimal("29100")));
        assertTrue(registry.canSpend("c1", new BigDecimal("29000")));
    }

    @Test
    void nonSuccessDoesNotIncreaseDailyTotal() {
        stubService.willReturn(PaymentStatus.FAILED);
        proxy.process(new PaymentRequest("c1", new BigDecimal("1000"), CurrencyCode.TRY, "4111111111111111"));

        assertTrue(registry.canSpend("c1", new BigDecimal("30000")));
    }

    @Test
    void dailyTotalResetsNextDay() {
        stubService.willReturn(PaymentStatus.SUCCESS);
        proxy.process(new PaymentRequest("c1", new BigDecimal("29000"), CurrencyCode.TRY, "4111111111111111"));
        assertFalse(registry.canSpend("c1", new BigDecimal("1001")));

        clock.advance(Duration.ofDays(1));

        assertTrue(registry.canSpend("c1", new BigDecimal("29000")));
    }

    @Test
    void exactlyReachingTheDailyLimitIsAllowed() {
        proxy.process(new PaymentRequest("c1", new BigDecimal("29500"), CurrencyCode.TRY, "4111111111111111"));

        PaymentResult atLimit = proxy.process(new PaymentRequest("c1", new BigDecimal("500"), CurrencyCode.TRY, "4111111111111111"));
        PaymentResult overLimit = proxy.process(new PaymentRequest("c1", new BigDecimal("0.01"), CurrencyCode.TRY, "4111111111111111"));

        assertEquals(PaymentStatus.SUCCESS, atLimit.getStatus());   // 29,500 + 500 = 30,000 is not over the limit
        assertEquals(PaymentStatus.BLOCKED, overLimit.getStatus());
    }

    @Test
    void customRegistryUsesGivenCustomersAndLimit() {
        AccessControlProxy custom = new AccessControlProxy(stubService,
                new CustomerRegistry(Set.of("x1"), new BigDecimal("100"), clock));

        assertEquals(PaymentStatus.BLOCKED,
                custom.process(new PaymentRequest("c1", new BigDecimal("10"), CurrencyCode.TRY, "4111111111111111")).getStatus());
        assertEquals(PaymentStatus.SUCCESS,
                custom.process(new PaymentRequest("x1", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111")).getStatus());
        assertEquals(PaymentStatus.BLOCKED,
                custom.process(new PaymentRequest("x1", new BigDecimal("1"), CurrencyCode.TRY, "4111111111111111")).getStatus());
    }

    @Test
    void blockedResultNamesNoProvider() {
        PaymentResult result = proxy.process(new PaymentRequest("c9", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111"));

        assertNull(result.getProviderName());
    }
}
