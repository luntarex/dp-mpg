package com.paygw.testutil;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.Set;

/** Configurable test double for {@link PaymentProvider}. */
public class StubProvider implements PaymentProvider {

    private final String name;
    private final Deque<PaymentStatus> scriptedStatuses = new ArrayDeque<>();
    private PaymentStatus defaultStatus = PaymentStatus.SUCCESS;
    private int callCount = 0;

    public StubProvider(String name) {
        this.name = name;
    }

    public StubProvider thenReturn(PaymentStatus status) {
        scriptedStatuses.addLast(status);
        return this;
    }

    public StubProvider defaultStatus(PaymentStatus status) {
        this.defaultStatus = status;
        return this;
    }

    public int getCallCount() {
        return callCount;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        callCount++;
        PaymentStatus status = scriptedStatuses.isEmpty() ? defaultStatus : scriptedStatuses.pollFirst();
        return new PaymentResult(status, status == PaymentStatus.SUCCESS ? "TX-" + callCount : null, name, status.name());
    }

    /** The real provider with this display name, or null for a made-up name. */
    @Override
    public ProviderType getType() {
        for (ProviderType type : ProviderType.values()) {
            if (type.getDisplayName().equals(name)) {
                return type;
            }
        }
        return null;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BigDecimal getFeeRate() {
        return BigDecimal.ZERO;
    }

    @Override
    public Set<CurrencyCode> supportedCurrencies() {
        return EnumSet.allOf(CurrencyCode.class);
    }
}
