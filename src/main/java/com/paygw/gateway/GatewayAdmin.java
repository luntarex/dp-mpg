package com.paygw.gateway;

import com.paygw.strategy.ProviderSelectionStrategy;

/**
 * Management operations on {@link PaymentGateway}: changing the strategy and
 * reading history/report data. Deliberately separate from {@link PaymentService}
 * (Interface Segregation), so code that only needs admin access cannot call
 * {@code process()} directly and bypass {@code AccessControlProxy}.
 */
public interface GatewayAdmin {

    void setStrategy(ProviderSelectionStrategy strategy);

    ProviderSelectionStrategy getStrategy();

    TransactionHistory getHistory();
}
