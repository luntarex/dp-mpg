package com.paygw.gateway;

import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;

public interface PaymentService {
    PaymentResult process(PaymentRequest request);
}
