package com.paygw.strategy;

import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * STRATEGY pattern - common base of the <b>ConcreteStrategy</b> classes.
 * TEMPLATE METHOD pattern - role: <b>AbstractClass</b>.
 * <p>
 * {@link #rank} is the template method. It enforces the part of the contract that is
 * the same for every strategy (drop providers that do not support the currency, never
 * touch the input list), then calls the {@link #order} hook, where each strategy only
 * decides the order. A new strategy cannot forget the currency filter.
 */
public abstract class AbstractSelectionStrategy implements ProviderSelectionStrategy {

    @Override
    public final List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers) {
        List<PaymentProvider> candidates = new ArrayList<>();   // a new list: the input is never modified
        for (PaymentProvider p : providers) {
            if (p.supportedCurrencies().contains(request.getCurrency())) {
                candidates.add(p);
            }
        }
        return candidates.isEmpty() ? candidates : order(request, candidates);
    }

    /**
     * Hook: puts the candidates in the order they should be tried.
     * {@code candidates} is a non-empty, modifiable list that already contains only
     * providers supporting the request's currency.
     */
    protected abstract List<PaymentProvider> order(PaymentRequest request, List<PaymentProvider> candidates);
}
