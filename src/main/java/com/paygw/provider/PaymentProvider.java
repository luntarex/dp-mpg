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

    String getName();

    BigDecimal getFeeRate();

    Set<CurrencyCode> supportedCurrencies();

    /**
     * The provider's stable identity, used by strategies that need to find a
     * specific provider (e.g. {@code PreferredProviderStrategy}). Prefer this
     * over comparing {@link #getName()} against a display name: the display
     * name is presentation text and can change without a compile error.
     * Defaults to {@code null} for test doubles that do not need an identity.
     */
    default ProviderType getType() {
        return null;
    }
}
