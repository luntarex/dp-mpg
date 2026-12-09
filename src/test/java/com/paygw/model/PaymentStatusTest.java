package com.paygw.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaymentStatusTest {

    @Test
    void onlyFailedIsRetryable() {
        assertTrue(PaymentStatus.FAILED.isRetryable());
        assertFalse(PaymentStatus.SUCCESS.isRetryable());
        assertFalse(PaymentStatus.DECLINED.isRetryable());
        assertFalse(PaymentStatus.BLOCKED.isRetryable());
    }
}
