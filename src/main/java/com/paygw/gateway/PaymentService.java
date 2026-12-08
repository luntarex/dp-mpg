package com.paygw.gateway;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;

/**
 * PROXY pattern - role: <b>Subject</b>.
 * <p>
 * Implemented by both {@code AccessControlProxy} (the Proxy) and
 * {@code PaymentGateway} (the RealSubject), so a caller can use either
 * one without knowing which it has.
 */
public interface PaymentService {
    PaymentResult process(PaymentRequest request);
}
