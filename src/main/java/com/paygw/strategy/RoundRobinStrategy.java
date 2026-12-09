package com.paygw.strategy;

import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * STRATEGY pattern - role: <b>ConcreteStrategy</b>.
 * TEMPLATE METHOD pattern - role: <b>ConcreteClass</b>.
 * <p>
 * Spreads the load: every call starts from the next provider in the list.
 * The remaining providers stay in the list as fallbacks. The rotation runs only
 * over the providers that support the currency (the base class filters first).
 * <p>
 * This strategy keeps state (the call counter), so create a new instance
 * when a fresh rotation is needed. Not thread-safe (the CLI is single-threaded).
 */
public class RoundRobinStrategy extends AbstractSelectionStrategy {

    private int counter = 0;

    @Override
    protected List<PaymentProvider> order(PaymentRequest request, List<PaymentProvider> candidates) {
        // floorMod never returns a negative index, even after the counter overflows
        int start = Math.floorMod(counter++, candidates.size());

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
