package com.paygw.provider.external;

/**
 * ADAPTER pattern - role: <b>Adaptee</b>.
 * <p>
 * Simulated legacy provider API: {@code double} amount in TL (kept on purpose, to show
 * the adapter's conversion), returns {@code false} when declined and throws
 * {@link QuickPayUnavailableException} when unreachable.
 */
public class QuickPayApi extends SimulatedApi {
    private static final double TL_LIMIT = 5000.0;

    public QuickPayApi() {
        super();
    }

    public boolean sendPayment(String cardNo, double amountTL) throws QuickPayUnavailableException {
        if (isUnavailable()) {
            throw new QuickPayUnavailableException("QuickPay service is unavailable");
        }
        return amountTL <= TL_LIMIT;
    }
}
