package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.PaymentProvider;

/**
 * DECORATOR pattern - role: <b>ConcreteDecorator</b>.
 * <p>
 * Logs the call and its result around the wrapped provider, with how long it took.
 */
public class LoggingDecorator extends PaymentProviderDecorator {

    public LoggingDecorator(PaymentProvider wrapped) {
        super(wrapped);
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        System.out.println("[LOG] -> " + wrapped.getName() + " " + request);
        long startNanos = System.nanoTime();
        PaymentResult result = wrapped.pay(request);
        long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000;
        System.out.println("[LOG] <- " + result.getStatus() + " (" + elapsedMillis + " ms)");
        return result;
    }
}
