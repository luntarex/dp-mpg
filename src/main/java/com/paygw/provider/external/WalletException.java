package com.paygw.provider.external;

/** Error of {@link EasyWalletApi}; {@link #isRetryable()} tells a technical error from a rejection. */
public class WalletException extends RuntimeException {
    private final boolean retryable;

    public WalletException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
