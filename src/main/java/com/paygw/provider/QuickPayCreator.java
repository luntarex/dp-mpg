package com.paygw.provider;

import com.paygw.provider.adapter.QuickPayAdapter;
import com.paygw.provider.external.QuickPayApi;
import java.math.BigDecimal;

/**
 * FACTORY METHOD pattern - role: <b>ConcreteCreator</b> for QuickPay.
 * <p>
 * Creates {@link QuickPayApi} and {@link QuickPayAdapter}, and defines QuickPay's fee rate.
 */
class QuickPayCreator extends ProviderCreator<QuickPayApi> {
    private static final BigDecimal FEE_RATE = new BigDecimal("0.020");

    @Override
    protected QuickPayApi createApi() {
        return new QuickPayApi();
    }

    @Override
    protected PaymentProvider createAdapter(QuickPayApi api) {
        return new QuickPayAdapter(api, FEE_RATE);
    }
}
