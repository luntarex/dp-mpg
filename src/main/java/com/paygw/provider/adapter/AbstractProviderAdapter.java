package com.paygw.provider.adapter;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

/**
 * ADAPTER pattern - role: common base of the <b>Adapter</b>s.
 * TEMPLATE METHOD pattern - role: <b>AbstractClass</b>.
 * <p>
 * {@link #pay} is the template method: it rejects an unsupported currency the
 * same way for every provider, then calls the {@link #doPay} hook, where each
 * adapter only converts the request for its API and maps the answer back.
 * The getters shared by all adapters also live here.
 */
public abstract class AbstractProviderAdapter implements PaymentProvider {
    private final ProviderType type;
    private final BigDecimal feeRate;
    private final Set<CurrencyCode> currencies;

    protected AbstractProviderAdapter(ProviderType type, BigDecimal feeRate, Set<CurrencyCode> currencies) {
        this.type = Objects.requireNonNull(type, "type");
        this.feeRate = Objects.requireNonNull(feeRate, "feeRate");
        this.currencies = Set.copyOf(currencies);
    }

    @Override
    public final PaymentResult pay(PaymentRequest request) {
        if (!currencies.contains(request.getCurrency())) {
            return PaymentResult.declined(getName(), getName() + " does not support " + request.getCurrency());
        }
        return doPay(request);
    }

    /** Hook: calls the provider's own API. The currency is already known to be supported. */
    protected abstract PaymentResult doPay(PaymentRequest request);

    @Override
    public ProviderType getType() {
        return type;
    }

    @Override
    public String getName() {
        return type.getDisplayName();
    }

    @Override
    public BigDecimal getFeeRate() {
        return feeRate;
    }

    @Override
    public Set<CurrencyCode> supportedCurrencies() {
        return currencies;
    }
}
