package com.paygw.provider.external;

import java.math.BigDecimal;

/**
 * ADAPTER pattern - role: <b>Adaptee</b>.
 * <p>
 * Simulated wallet API: amount in TRY, returns a reference string and throws
 * {@link WalletException} (retryable or not) on errors.
 */
public class EasyWalletApi extends SimulatedApi {
    private static final BigDecimal LIMIT_TRY = new BigDecimal("50000");
    private int nextRef;

    public EasyWalletApi() {
        super();
        this.nextRef = 1;
    }

    public String transfer(String walletID, BigDecimal amountInTRY) {
        if (isUnavailable()) {
            throw new WalletException("EasyWallet service is unavailable", true);
        }
        if (amountInTRY.compareTo(LIMIT_TRY) > 0) {
            throw new WalletException("Wallet limit exceeded", false);
        }
        return "EW-" + nextRef++;
    }
}
