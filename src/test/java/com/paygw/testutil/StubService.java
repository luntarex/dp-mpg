package com.paygw.testutil;

import com.paygw.gateway.PaymentService;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;

/** Configurable test double for {@link PaymentService}, standing in for the gateway. */
public class StubService implements PaymentService {

    private PaymentStatus nextStatus = PaymentStatus.SUCCESS;
    private int callCount = 0;

    public StubService willReturn(PaymentStatus status) {
        this.nextStatus = status;
        return this;
    }

    public int getCallCount() {
        return callCount;
    }

    @Override
    public PaymentResult process(PaymentRequest request) {
        callCount++;
        return new PaymentResult(nextStatus, nextStatus == PaymentStatus.SUCCESS ? "TX-" + callCount : null,
                "StubProvider", nextStatus.name());
    }
}
