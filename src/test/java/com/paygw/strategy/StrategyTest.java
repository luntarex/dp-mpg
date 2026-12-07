package com.paygw.strategy;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrategyTest {

    private final List<PaymentProvider> providers = StubProvider.projectProviders();

    private static PaymentRequest request(CurrencyCode currency) {
        return new PaymentRequest("c1", new BigDecimal("100"), currency, "4111111111111111");
    }

    private static List<String> names(List<PaymentProvider> ranked) {
        List<String> result = new ArrayList<>();
        for (PaymentProvider p : ranked) {
            result.add(p.getName());
        }
        return result;
    }

    // ---------- LowestFeeStrategy ----------

    @Test
    void lowestFee_try_ordersByFee() {
        List<PaymentProvider> ranked = new LowestFeeStrategy().rank(request(CurrencyCode.TRY), providers);
        assertEquals(List.of("EasyWallet", "QuickPay", "GlobalCard"), names(ranked));
    }

    @Test
    void lowestFee_usd_onlyGlobalCardSupportsIt() {
        List<PaymentProvider> ranked = new LowestFeeStrategy().rank(request(CurrencyCode.USD), providers);
        assertEquals(List.of("GlobalCard"), names(ranked));
    }

    @Test
    void lowestFee_eur_filtersQuickPay() {
        List<PaymentProvider> ranked = new LowestFeeStrategy().rank(request(CurrencyCode.EUR), providers);
        assertEquals(List.of("EasyWallet", "GlobalCard"), names(ranked));
    }

    // ---------- CurrencyBasedStrategy ----------

    @Test
    void currencyBased_defaultPreferences() {
        CurrencyBasedStrategy strategy = new CurrencyBasedStrategy();
        assertEquals(List.of("QuickPay", "EasyWallet", "GlobalCard"),
                names(strategy.rank(request(CurrencyCode.TRY), providers)));
        assertEquals(List.of("GlobalCard"),
                names(strategy.rank(request(CurrencyCode.USD), providers)));
        assertEquals(List.of("GlobalCard", "EasyWallet"),
                names(strategy.rank(request(CurrencyCode.EUR), providers)));
    }

    // ---------- RoundRobinStrategy ----------

    @Test
    void roundRobin_startsFromNextProviderOnEveryCall() {
        RoundRobinStrategy strategy = new RoundRobinStrategy();
        List<String> firstChoices = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            firstChoices.add(strategy.rank(request(CurrencyCode.TRY), providers).get(0).getName());
        }
        // demo scenario 12: QuickPay, GlobalCard, EasyWallet, then it wraps around
        assertEquals(List.of("QuickPay", "GlobalCard", "EasyWallet", "QuickPay"), firstChoices);
    }

    @Test
    void roundRobin_keepsOtherProvidersAsFallbacks() {
        List<PaymentProvider> ranked = new RoundRobinStrategy().rank(request(CurrencyCode.TRY), providers);
        assertEquals(3, ranked.size());
    }

    @Test
    void roundRobin_rotatesOnlyOverSupportingProviders() {
        RoundRobinStrategy strategy = new RoundRobinStrategy();
        assertEquals(List.of("GlobalCard", "EasyWallet"),
                names(strategy.rank(request(CurrencyCode.EUR), providers)));
        assertEquals(List.of("EasyWallet", "GlobalCard"),
                names(strategy.rank(request(CurrencyCode.EUR), providers)));
    }

    // ---------- PreferredProviderStrategy ----------

    @Test
    void preferred_isMovedToFront_othersRemainAsFallbacks() {
        PreferredProviderStrategy strategy = new PreferredProviderStrategy(ProviderType.GLOBALCARD);
        assertEquals(List.of("GlobalCard", "QuickPay", "EasyWallet"),
                names(strategy.rank(request(CurrencyCode.TRY), providers)));
    }

    @Test
    void preferred_isFilteredOutIfCurrencyNotSupported() {
        PreferredProviderStrategy strategy = new PreferredProviderStrategy(ProviderType.QUICKPAY);
        assertEquals(List.of("GlobalCard"),
                names(strategy.rank(request(CurrencyCode.USD), providers)));
    }

    // ---------- common behaviour ----------

    @Test
    void allStrategies_returnEmptyListWhenNoProviderSupportsCurrency() {
        List<PaymentProvider> onlyTry = List.of(providers.get(0)); // QuickPay: TRY only
        List<ProviderSelectionStrategy> strategies = List.of(
                new LowestFeeStrategy(), new CurrencyBasedStrategy(),
                new RoundRobinStrategy(), new PreferredProviderStrategy(ProviderType.QUICKPAY));
        for (ProviderSelectionStrategy s : strategies) {
            assertTrue(s.rank(request(CurrencyCode.USD), onlyTry).isEmpty(), s.getName());
        }
    }

    @Test
    void allStrategies_doNotModifyInputList() {
        List<PaymentProvider> input = new ArrayList<>(providers);
        List<PaymentProvider> copy = new ArrayList<>(input);
        new LowestFeeStrategy().rank(request(CurrencyCode.TRY), input);
        new CurrencyBasedStrategy().rank(request(CurrencyCode.TRY), input);
        new RoundRobinStrategy().rank(request(CurrencyCode.TRY), input);
        new PreferredProviderStrategy(ProviderType.EASYWALLET).rank(request(CurrencyCode.TRY), input);
        assertEquals(copy, input);
    }
}
