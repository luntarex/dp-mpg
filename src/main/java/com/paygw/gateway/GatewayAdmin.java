package com.paygw.gateway;

import com.paygw.strategy.ProviderSelectionStrategy;

/**
 * Management view of the gateway: change the strategy and read the history.
 * <p>
 * It deliberately has no {@code process(...)} method. The CLI receives the gateway
 * only through this interface, so it cannot send a payment directly to the gateway
 * and skip {@code AccessControlProxy}: the compiler prevents it (Interface Segregation).
 */
public interface GatewayAdmin {

    /** Changes the provider selection algorithm at runtime. */
    void setStrategy(ProviderSelectionStrategy strategy);

    ProviderSelectionStrategy getStrategy();

    TransactionHistory getHistory();
}
