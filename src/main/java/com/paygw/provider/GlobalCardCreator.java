package com.paygw.provider;

import com.paygw.provider.adapter.GlobalCardAdapter;
import com.paygw.provider.external.GlobalCardApi;
import java.math.BigDecimal;

/**
 * FACTORY METHOD pattern - role: <b>ConcreteCreator</b> for GlobalCard.
 * <p>
 * Creates {@link GlobalCardApi} and {@link GlobalCardAdapter}, and defines GlobalCard's fee rate.
 */
class GlobalCardCreator extends ProviderCreator<GlobalCardApi> {
    private static final BigDecimal FEE_RATE = new BigDecimal("0.029");

    @Override
    protected GlobalCardApi createApi() {
        return new GlobalCardApi();
    }

    @Override
    protected PaymentProvider createAdapter(GlobalCardApi api) {
        return new GlobalCardAdapter(api, FEE_RATE);
    }
}
