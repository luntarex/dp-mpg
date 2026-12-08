package com.paygw.strategy;

import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;

import java.util.Comparator;
import java.util.List;

/**
 * STRATEGY pattern - role: <b>ConcreteStrategy</b>.
 * <p>
 * Tries the cheapest provider first: providers are sorted by fee rate, lowest first.
 */
public class LowestFeeStrategy implements ProviderSelectionStrategy {

    @Override
    public List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers) {
        List<PaymentProvider> candidates =
                ProviderSelectionStrategy.supporting(request.getCurrency(), providers);
        // BigDecimal must be compared with compareTo, not equals
        candidates.sort(Comparator.comparing(PaymentProvider::getFeeRate));
        return candidates;
    }

    @Override
    public String getName() {
        return "Lowest Fee";
    }
}
