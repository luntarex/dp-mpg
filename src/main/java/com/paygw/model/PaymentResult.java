package com.paygw.model;

public final class PaymentResult {
    private final PaymentStatus status;
    private final String transactionID;
    private final String providerName;
    private final String message;

    public PaymentResult(PaymentStatus status, String transactionID, String providerName, String message) {
        this.status = status;
        this.transactionID = transactionID;
        this.providerName = providerName;
        this.message = message;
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
