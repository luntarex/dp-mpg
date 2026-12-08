package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;

public class RetryDecorator extends PaymentProviderDecorator {

    private final int maxAttempts;

    public RetryDecorator(PaymentProvider wrapped, int maxAttempts) {
        super(wrapped);
        this.maxAttempts = maxAttempts;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        PaymentResult result;
        int attempt = 1;
        while (true) {
            if (attempt > 1) {
                System.out.println("[RETRY] attempt " + attempt + "/" + maxAttempts);
            }
            result = wrapped.pay(request);
            if (result.getStatus() != PaymentStatus.FAILED || attempt >= maxAttempts) {
                return result;
            }
            attempt++;
        }
    }
}
