package com.paygw.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaymentResultTest {

    @Test
    void successKeepsTransactionAndProvider() {
        PaymentResult r = PaymentResult.success("TX-1", "QuickPay");

        assertTrue(r.isSuccess());
        assertEquals("TX-1", r.getTransactionID());
        assertEquals("QuickPay", r.getProviderName());
    }

    @Test
    void nonSuccessResultsHaveNoTransaction() {
        assertEquals(PaymentStatus.DECLINED, PaymentResult.declined("QuickPay", "limit").getStatus());
        assertEquals(PaymentStatus.FAILED, PaymentResult.failed("QuickPay", "down").getStatus());
        assertNull(PaymentResult.failed("QuickPay", "down").getTransactionID());

        PaymentResult blocked = PaymentResult.blocked("customer not registered");
        assertEquals(PaymentStatus.BLOCKED, blocked.getStatus());
        assertNull(blocked.getProviderName());
    }

    @Test
    void statusIsRequired() {
        assertThrows(NullPointerException.class, () -> new PaymentResult(null, null, null, "x"));
    }
}
