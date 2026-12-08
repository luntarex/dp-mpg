package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import java.util.Optional;

public class FraudCheckDecorator extends PaymentProviderDecorator {

    private final FraudRules fraudRules;

    public FraudCheckDecorator(PaymentProvider wrapped, FraudRules fraudRules) {
        super(wrapped);
        this.fraudRules = fraudRules;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        Optional<String> violation = fraudRules.check(request);
        if (violation.isPresent()) {
            System.out.println("[FRAUD] blocked: " + violation.get());
            return new PaymentResult(PaymentStatus.BLOCKED, null, wrapped.getName(), violation.get());
        }
        return wrapped.pay(request);
    }
}
