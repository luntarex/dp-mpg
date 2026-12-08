package com.paygw.model;

public enum PaymentStatus {
    SUCCESS,
    FAILED,
    DECLINED,
    BLOCKED;

    /**
     * Whether this status is a technical failure that can be retried (by
     * {@code RetryDecorator}) or failed over to the next provider (by
     * {@code PaymentGateway}). The single source of truth for that rule.
     */
    public boolean isRetryable() {
        return this == FAILED;
    }
}
