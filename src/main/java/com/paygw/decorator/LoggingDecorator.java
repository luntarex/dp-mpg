package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.PaymentProvider;

public class LoggingDecorator extends PaymentProviderDecorator {

    public LoggingDecorator(PaymentProvider wrapped) {
        super(wrapped);
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        System.out.println("[LOG] -> " + wrapped.getName() + " " + request);
        long start = System.currentTimeMillis();
        PaymentResult result = wrapped.pay(request);
        long elapsed = System.currentTimeMillis() - start;
        System.out.println("[LOG] <- " + result.getStatus() + " (" + elapsed + " ms)");
        return result;
    }
}
