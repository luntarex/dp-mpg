package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;

/**
 * DECORATOR pattern - role: <b>ConcreteDecorator</b>.
 * <p>
 * Repeats the call while the result is FAILED (a technical failure), up to
 * {@code maxAttempts} times in total. A DECLINED or BLOCKED result is final
 * and is returned immediately.
 */
public class RetryDecorator extends PaymentProviderDecorator {

    private final int maxAttempts;

    public RetryDecorator(PaymentProvider wrapped, int maxAttempts) {
        super(wrapped);
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1, was " + maxAttempts);
        }
        this.maxAttempts = maxAttempts;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        PaymentResult result = wrapped.pay(request);
        for (int attempt = 2; attempt <= maxAttempts && result.getStatus() == PaymentStatus.FAILED; attempt++) {
            System.out.println("[RETRY] attempt " + attempt + "/" + maxAttempts);
            result = wrapped.pay(request);
        }
        return result;
    }
}
