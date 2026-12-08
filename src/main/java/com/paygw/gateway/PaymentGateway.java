package com.paygw.gateway;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import com.paygw.strategy.ProviderSelectionStrategy;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * STRATEGY pattern - role: <b>Context</b>.
 * PROXY pattern - role: <b>RealSubject</b> (wrapped by {@code AccessControlProxy}).
 * <p>
 * Asks the current {@link ProviderSelectionStrategy} for an ordered list of
 * providers and tries them one by one:
 * <ul>
 *   <li>{@code SUCCESS}, {@code DECLINED}, {@code BLOCKED}: stop and return the result.</li>
 *   <li>A retryable (technical) failure: fail over to the next provider
 *       with the <b>same</b> request object, so the paymentID stays the same.</li>
 * </ul>
 * The strategy decides "in which order", the gateway decides "when to move on".
 * <p>
 * Implements {@link GatewayAdmin} as well as {@link PaymentService} so that
 * {@code AppSystem} can hand out management access (strategy, history) without
 * also exposing {@code process()}, which must only be called through the proxy.
 */
public class PaymentGateway implements PaymentService, GatewayAdmin {

    private final List<PaymentProvider> providers;
    private final TransactionHistory history;
    private ProviderSelectionStrategy strategy;

    public PaymentGateway(List<PaymentProvider> providers, ProviderSelectionStrategy strategy) {
        this(providers, strategy, Clock.systemDefaultZone());
    }

    public PaymentGateway(List<PaymentProvider> providers, ProviderSelectionStrategy strategy, Clock clock) {
        this.providers = List.copyOf(providers);
        this.strategy = Objects.requireNonNull(strategy, "strategy");
        this.history = new TransactionHistory(clock);
    }

    /** Changes the selection algorithm at runtime. */
    @Override
    public void setStrategy(ProviderSelectionStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "strategy");
        System.out.println("[GATEWAY] strategy changed to " + strategy.getName());
    }

    @Override
    public ProviderSelectionStrategy getStrategy() {
        return strategy;
    }

    public List<PaymentProvider> getProviders() {
        return providers;
    }

    @Override
    public TransactionHistory getHistory() {
        return history;
    }

    @Override
    public PaymentResult process(PaymentRequest request) {
        List<PaymentProvider> ranked = strategy.rank(request, providers);
        System.out.println("[GATEWAY] strategy=" + strategy.getName() + ", order=" + names(ranked));

        if (ranked.isEmpty()) {
            String message = "no provider supports " + request.getCurrency();
            System.out.println("[GATEWAY] " + message);
            return PaymentResult.declined(null, message);
        }

        PaymentResult last = null;
        for (int i = 0; i < ranked.size(); i++) {
            PaymentProvider provider = ranked.get(i);
            last = provider.pay(request);
            history.record(request, provider, last);

            if (!last.getStatus().isRetryable()) {
                // SUCCESS, DECLINED and BLOCKED are final: no failover
                System.out.println("[GATEWAY] " + provider.getName() + " -> " + last.getStatus());
                return last;
            }
            if (i + 1 < ranked.size()) {
                System.out.println("[GATEWAY] " + provider.getName() + " FAILED -> failover to "
                        + ranked.get(i + 1).getName());
            }
        }

        System.out.println("[GATEWAY] all providers failed");
        return new PaymentResult(PaymentStatus.FAILED, last.getTransactionID(), last.getProviderName(),
                "all providers failed (last: " + last.getMessage() + ")");
    }

    private static List<String> names(List<PaymentProvider> list) {
        List<String> result = new ArrayList<>();
        for (PaymentProvider p : list) {
            result.add(p.getName());
        }
        return Collections.unmodifiableList(result);
    }
}
