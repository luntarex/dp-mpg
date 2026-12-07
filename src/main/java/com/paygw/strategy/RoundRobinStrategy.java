package com.paygw.strategy;

import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * STRATEGY pattern - role: <b>ConcreteStrategy</b>.
 * <p>
 * Spreads the load: every call starts from the next provider in the list.
 * The remaining providers stay in the list as fallbacks.
 * <p>
 * This strategy keeps state (the call counter), so create a new instance
 * when a fresh rotation is needed. Not thread-safe (the CLI is single-threaded).
 */
public class RoundRobinStrategy implements ProviderSelectionStrategy {

    private int counter = 0;

    @Override
    public List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers) {
        // Filter first, then rotate, so the rotation only runs over providers that can actually pay
        List<PaymentProvider> candidates =
                ProviderSelectionStrategy.supporting(request.getCurrency(), providers);
        if (candidates.isEmpty()) {
            return candidates;
        }
        int start = counter % candidates.size();
        counter++;

        List<PaymentProvider> rotated = new ArrayList<>(candidates.size());
        for (int i = 0; i < candidates.size(); i++) {
            rotated.add(candidates.get((start + i) % candidates.size()));
        }
        return rotated;
    }

    @Override
    public String getName() {
        return "Round Robin";
    }
}
