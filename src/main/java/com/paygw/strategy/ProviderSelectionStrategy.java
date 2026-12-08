package com.paygw.strategy;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;

import java.util.ArrayList;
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

    /** Shared helper: keeps only the providers that support the given currency (order is preserved). */
    static List<PaymentProvider> supporting(CurrencyCode currency, List<PaymentProvider> providers) {
        List<PaymentProvider> result = new ArrayList<>();
        for (PaymentProvider p : providers) {
            if (p.supportedCurrencies().contains(currency)) {
                result.add(p);
            }
        }
        return result;
    }
}
