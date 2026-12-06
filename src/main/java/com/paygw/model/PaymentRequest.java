package com.paygw.model;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public final class PaymentRequest {
private final String paymentID;
private final String customerID;
private final BigDecimal amount;
private final CurrencyCode currency;
private final String cardNumber;

public PaymentRequest(String customerID, BigDecimal amount,
                      CurrencyCode currency, String cardNumber) {
    if (customerID == null || currency == null || cardNumber == null) {
        throw new IllegalArgumentException("customerID, currency and cardNumber are required");
    }
    if (amount == null || amount.signum() <= 0) {
        throw new IllegalArgumentException("amount must be positive");
    }
    this.paymentID = UUID.randomUUID().toString();
    this.customerID = customerID;
    this.amount = amount.setScale(2, RoundingMode.HALF_UP);
    this.currency = currency;
    this.cardNumber = cardNumber;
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
public BigDecimal getAmountInTRY(){
    return currency.toTRY(amount);
}
@Override
public String toString() {
return "PaymentRequest[id =" + paymentID.substring(0,8) +
        ", customer=" + customerID + ", amount=" + amount + " " + currency + "]";      
}
 }
