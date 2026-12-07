package com.paygw.strategy;

import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;

import java.util.List;
import java.util.Objects;

/**
 * STRATEGY pattern - role: <b>ConcreteStrategy</b>.
 * <p>
 * Puts the provider chosen by the user first; the others stay as fallbacks.
 * If the preferred provider does not support the currency, it is filtered out
 * like any other provider.
 */
public class PreferredProviderStrategy implements ProviderSelectionStrategy {

    private final ProviderType preferred;

    public PreferredProviderStrategy(ProviderType preferred) {
        this.preferred = Objects.requireNonNull(preferred, "preferred");
    }

    @Override
    public List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers) {
        List<PaymentProvider> candidates =
                ProviderSelectionStrategy.supporting(request.getCurrency(), providers);
        for (int i = 0; i < candidates.size(); i++) {
            if (candidates.get(i).getName().equals(preferred.getDisplayName())) {
                candidates.add(0, candidates.remove(i));
                break;
            }
        }
        return candidates;
    }

    public ProviderType getPreferred() {
        return preferred;
    }

    @Override
    public String getName() {
        return "Preferred Provider (" + preferred.getDisplayName() + ")";
    }
}
