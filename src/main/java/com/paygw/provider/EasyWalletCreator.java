package com.paygw.provider;

import com.paygw.provider.adapter.EasyWalletAdapter;
import com.paygw.provider.external.EasyWalletApi;
import java.math.BigDecimal;

/**
 * FACTORY METHOD pattern - role: <b>ConcreteCreator</b> for EasyWallet.
 * <p>
 * Creates {@link EasyWalletApi} and {@link EasyWalletAdapter}, and defines EasyWallet's fee rate.
 */
class EasyWalletCreator extends ProviderCreator<EasyWalletApi> {
    private static final BigDecimal FEE_RATE = new BigDecimal("0.015");

    @Override
    protected EasyWalletApi createApi() {
        return new EasyWalletApi();
    }

    @Override
    protected PaymentProvider createAdapter(EasyWalletApi api) {
        return new EasyWalletAdapter(api, FEE_RATE);
    }
}
