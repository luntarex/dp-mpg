package com.paygw.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

/**
 * An immutable payment request. The amount is rounded to 2 decimals and must be at least 0.01 after rounding.
 * The paymentID stays the same across retries and failovers.
 */
public final class PaymentRequest {
    private final String paymentID;
    private final String customerID;
    private final BigDecimal amount;
    private final CurrencyCode currency;
    private final String cardNumber;

    /** Creates a request with a new random paymentID. */
    public PaymentRequest(String customerID, BigDecimal amount, CurrencyCode currency, String cardNumber) {
        this(UUID.randomUUID().toString(), customerID, amount, currency, cardNumber);
    }

    private PaymentRequest(String paymentID, String customerID, BigDecimal amount,
                           CurrencyCode currency, String cardNumber) {
        if (customerID == null || currency == null || cardNumber == null) {
            throw new IllegalArgumentException("customerID, currency and cardNumber are required");
        }
        // Round first, then check: 0.004 would otherwise pass and become 0.00
        BigDecimal rounded = amount == null ? null : amount.setScale(2, RoundingMode.HALF_UP);
        if (rounded == null || rounded.signum() <= 0) {
            throw new IllegalArgumentException("amount must be at least 0.01");
        }
        this.paymentID = Objects.requireNonNull(paymentID, "paymentID");
        this.customerID = customerID;
        this.amount = rounded;
        this.currency = currency;
        this.cardNumber = cardNumber;
    }

    /** Creates a request with a known paymentID, so tests can be deterministic. */
    public static PaymentRequest withId(String paymentID, String customerID, BigDecimal amount,
                                        CurrencyCode currency, String cardNumber) {
        return new PaymentRequest(paymentID, customerID, amount, currency, cardNumber);
    }

    public String getPaymentID() {
        return paymentID;
    }

    public String getCustomerID() {
        return customerID;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public CurrencyCode getCurrency() {
        return currency;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public BigDecimal getAmountInTRY() {
        return currency.toTRY(amount);
    }

    @Override
    public String toString() {
        return "PaymentRequest[id=" + paymentID.substring(0, Math.min(8, paymentID.length()))
                + ", customer=" + customerID + ", amount=" + amount + " " + currency + "]";
    }
}
