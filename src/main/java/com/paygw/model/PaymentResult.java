package com.paygw.model;

import java.util.Objects;

/**
 * Outcome of a payment. Prefer the named factory methods ({@link #success},
 * {@link #declined}, {@link #failed}, {@link #blocked}) over the constructor:
 * they make it clear which fields are empty.
 */
public final class PaymentResult {
    private final PaymentStatus status;
    private final String transactionID;
    private final String providerName;
    private final String message;

    public PaymentResult(PaymentStatus status, String transactionID, String providerName, String message) {
        this.status = Objects.requireNonNull(status, "status");
        this.transactionID = transactionID;
        this.providerName = providerName;
        this.message = message;
    }

    /** The provider approved the payment. */
    public static PaymentResult success(String transactionID, String providerName) {
        return new PaymentResult(PaymentStatus.SUCCESS, transactionID, providerName, "Approved");
    }

    /** Business rejection by the provider (final, no retry or failover). */
    public static PaymentResult declined(String providerName, String message) {
        return new PaymentResult(PaymentStatus.DECLINED, null, providerName, message);
    }

    /** Technical error (retryable, see {@link PaymentStatus#isRetryable()}). */
    public static PaymentResult failed(String providerName, String message) {
        return new PaymentResult(PaymentStatus.FAILED, null, providerName, message);
    }

    /** Stopped by a check before any provider was charged. */
    public static PaymentResult blocked(String message) {
        return new PaymentResult(PaymentStatus.BLOCKED, null, null, message);
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getTransactionID() {
        return transactionID;
    }

    public String getProviderName() {
        return providerName;
    }

    public String getMessage() {
        return message;
    }

    public boolean isSuccess() {
        return status == PaymentStatus.SUCCESS;
    }

    @Override
    public String toString() {
        return "PaymentResult[" + status + ", " + providerName + ", tx=" + transactionID + ", " + message + "]";
    }
}
