package com.paygw.proxy;

import com.paygw.gateway.PaymentService;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import java.math.BigDecimal;

/**
 * PROXY pattern - role: <b>Proxy</b> (protection proxy).
 * <p>
 * Sits in front of the payment service. A request blocked here never reaches
 * the gateway: no strategy, no provider, no history entry.
 */
public class AccessControlProxy implements PaymentService {

    private final PaymentService real;
    private final CustomerRegistry registry;

    public AccessControlProxy(PaymentService real, CustomerRegistry registry) {
        this.real = real;
        this.registry = registry;
    }

    @Override
    public PaymentResult process(PaymentRequest request) {
        String customerID = request.getCustomerID();

        if (!registry.isRegistered(customerID)) {
            System.out.println("[PROXY] access denied: customer " + customerID + " not registered");
            return new PaymentResult(PaymentStatus.BLOCKED, null, null, "customer not registered");
        }

        BigDecimal amountTry = request.getAmountInTRY();
        if (!registry.canSpend(customerID, amountTry)) {
            System.out.println("[PROXY] access denied: daily limit exceeded");
            return new PaymentResult(PaymentStatus.BLOCKED, null, null, "daily limit exceeded");
        }

        PaymentResult result = real.process(request);
        if (result.isSuccess()) {
            registry.recordSpending(customerID, amountTry);
        }
        return result;
    }
}
