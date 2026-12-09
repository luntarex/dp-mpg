package com.paygw.strategy;

import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;

import java.util.List;

/**
 * STRATEGY pattern - role: <b>Strategy</b>.
 * <p>
 * Decides in which order the payment providers should be tried for a request.
 * {@code PaymentGateway} (the Context) tries them one by one and moves to the
 * next provider only on a technical failure (failover).
 * <p>
 * Returning an ordered list instead of a single provider keeps the failover
 * logic in the gateway, so it does not have to be repeated in every strategy.
 * Concrete strategies extend {@link AbstractSelectionStrategy}.
 */
public interface ProviderSelectionStrategy {

    /**
     * Returns the providers that can handle the request, in the order they
     * should be tried. Providers that do not support the request's currency
     * are left out. The input list is never modified.
     */
    List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers);

    /** Human readable name, used in the CLI and in logs. */
    String getName();
}
