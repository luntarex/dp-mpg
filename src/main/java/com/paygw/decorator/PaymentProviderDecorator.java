package com.paygw.decorator;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;
import java.math.BigDecimal;
import java.util.Set;

public abstract class PaymentProviderDecorator implements PaymentProvider {

    protected final PaymentProvider wrapped;

    protected PaymentProviderDecorator(PaymentProvider wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        return wrapped.pay(request);
    }

    @Override
    public ProviderType getType() {
        return wrapped.getType();
    }

    @Override
    public String getName() {
        return wrapped.getName();
    }

    @Override
    public BigDecimal getFeeRate() {
        return wrapped.getFeeRate();
    }

    @Override
    public Set<CurrencyCode> supportedCurrencies() {
        return wrapped.supportedCurrencies();
    }
}
