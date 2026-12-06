package com.paygw.provider;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import java.math.BigDecimal;
import java.util.Set;

public interface PaymentProvider {
    PaymentResult pay(PaymentRequest request);

    String getName();

    BigDecimal getFeeRate();

    Set<CurrencyCode> supportedCurrencies();
}
