package com.paygw.provider;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import java.math.BigDecimal;
import java.util.Set;

/**
 * ADAPTER pattern - role: <b>Target</b>.
 * FACTORY pattern - role: <b>Product</b>.
 * DECORATOR pattern - role: <b>Component</b>.
 * <p>
 * The single interface the rest of the system uses for every payment provider.
 * Expected outcomes are returned as a {@link PaymentResult} status, never thrown.
 */
public interface PaymentProvider {
    PaymentResult pay(PaymentRequest request);

    /** Which provider this is. Use this, not {@link #getName()}, to identify a provider. */
    ProviderType getType();

    /** Display name, for logs and reports only. */
    String getName();

    BigDecimal getFeeRate();

    Set<CurrencyCode> supportedCurrencies();
}
