package com.paygw.decorator;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import java.util.Optional;

/**
 * DECORATOR pattern - role: <b>ConcreteDecorator</b>.
 * <p>
 * Checks {@link FraudRules} before forwarding the call; a violation short-circuits
 * the chain, so the wrapped provider (and anything below it, such as RetryDecorator)
 * is never called.
 */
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
            // providerName is kept for now (see design doc trade-off: fraud is checked
            // per provider chain, so a blocked result still names the chain it ran on)
            return new PaymentResult(PaymentStatus.BLOCKED, null, wrapped.getName(), violation.get());
        }
        return wrapped.pay(request);
    }
}
