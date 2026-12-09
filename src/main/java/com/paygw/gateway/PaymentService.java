package com.paygw.gateway;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;

/**
 * PROXY pattern - role: <b>Subject</b>.
 * <p>
 * The payment service seen by clients. Implemented by {@link PaymentGateway} (RealSubject)
 * and by {@code AccessControlProxy} (Proxy), so the client cannot tell them apart.
 */
public interface PaymentService {
    PaymentResult process(PaymentRequest request);
}
