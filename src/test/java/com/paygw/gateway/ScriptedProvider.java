package com.paygw.gateway;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Test double: returns the statuses it was given, in order (the last one repeats),
 * and remembers every request it received.
 */
class ScriptedProvider implements PaymentProvider {

    private final String name;
    private final BigDecimal feeRate;
    private final Set<CurrencyCode> currencies;
    private final Deque<PaymentStatus> script = new ArrayDeque<>();
    private PaymentStatus lastStatus = PaymentStatus.SUCCESS;
    final List<PaymentRequest> received = new ArrayList<>();

    ScriptedProvider(String name, String feeRate, Set<CurrencyCode> currencies, PaymentStatus... statuses) {
        this.name = name;
        this.feeRate = new BigDecimal(feeRate);
        this.currencies = currencies;
        script.addAll(List.of(statuses));
    }

    static ScriptedProvider tryOnly(String name, String fee, PaymentStatus... statuses) {
        return new ScriptedProvider(name, fee, EnumSet.of(CurrencyCode.TRY), statuses);
    }

    static ScriptedProvider all(String name, String fee, PaymentStatus... statuses) {
        return new ScriptedProvider(name, fee, EnumSet.allOf(CurrencyCode.class), statuses);
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        received.add(request);
        if (!script.isEmpty()) {
            lastStatus = script.poll();
        }
        return new PaymentResult(lastStatus, name + "-TX" + received.size(), name, "scripted " + lastStatus);
    }

    int calls() {
        return received.size();
    }

    /** The real provider with this display name, or null for a made-up name such as "First". */
    @Override public ProviderType getType() {
        for (ProviderType type : ProviderType.values()) {
            if (type.getDisplayName().equals(name)) {
                return type;
            }
        }
        return null;
    }
    @Override public String getName() { return name; }
    @Override public BigDecimal getFeeRate() { return feeRate; }
    @Override public Set<CurrencyCode> supportedCurrencies() { return currencies; }
}
