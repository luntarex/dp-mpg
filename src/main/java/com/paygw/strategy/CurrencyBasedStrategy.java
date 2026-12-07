package com.paygw.strategy;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * STRATEGY pattern - role: <b>ConcreteStrategy</b>.
 * <p>
 * Uses a fixed preference order for each currency (e.g. a local provider
 * for TRY, an international card provider for USD). Providers that support
 * the currency but are not in the preference list are tried last.
 */
public class CurrencyBasedStrategy implements ProviderSelectionStrategy {

    private final Map<CurrencyCode, List<ProviderType>> preferences;

    /** Default preferences of the project. */
    public CurrencyBasedStrategy() {
        this(defaultPreferences());
    }

    /** Custom preferences (useful in tests). */
    public CurrencyBasedStrategy(Map<CurrencyCode, List<ProviderType>> preferences) {
        this.preferences = new EnumMap<>(preferences);
    }

    private static Map<CurrencyCode, List<ProviderType>> defaultPreferences() {
        Map<CurrencyCode, List<ProviderType>> map = new EnumMap<>(CurrencyCode.class);
        map.put(CurrencyCode.TRY, List.of(ProviderType.QUICKPAY, ProviderType.EASYWALLET, ProviderType.GLOBALCARD));
        map.put(CurrencyCode.USD, List.of(ProviderType.GLOBALCARD));
        map.put(CurrencyCode.EUR, List.of(ProviderType.GLOBALCARD, ProviderType.EASYWALLET));
        return map;
    }

    @Override
    public List<PaymentProvider> rank(PaymentRequest request, List<PaymentProvider> providers) {
        List<PaymentProvider> candidates =
                ProviderSelectionStrategy.supporting(request.getCurrency(), providers);
        List<ProviderType> order = preferences.getOrDefault(request.getCurrency(), List.of());

        // Provider names are matched through ProviderType.getDisplayName(), never with hard-coded strings
        List<String> preferredNames = new ArrayList<>();
        for (ProviderType type : order) {
            preferredNames.add(type.getDisplayName());
        }

        // Stable sort: providers missing from the preference list keep their original order at the end
        candidates.sort(Comparator.comparingInt(p -> {
            int index = preferredNames.indexOf(p.getName());
            return index == -1 ? Integer.MAX_VALUE : index;
        }));
        return candidates;
    }

    @Override
    public String getName() {
        return "Currency Based";
    }
}
