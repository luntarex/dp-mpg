package com.paygw.model;

public enum PaymentStatus {
    SUCCESS,
    FAILED,
    DECLINED,
    BLOCKED;

    /**
     * True only for a technical error ({@link #FAILED}): the same request may be
     * retried or sent to another provider. SUCCESS, DECLINED and BLOCKED are final.
     */
    public boolean isRetryable() {
        return this == FAILED;
    }
}
