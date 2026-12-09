package com.paygw.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaymentRequestTest {

    @Test
    void withIdKeepsTheGivenId() {
        PaymentRequest r = PaymentRequest.withId("P-1", "c1", new BigDecimal("10"), CurrencyCode.TRY, "4111");

        assertEquals("P-1", r.getPaymentID());
    }

    @Test
    void constructorGeneratesUniqueIds() {
        PaymentRequest a = new PaymentRequest("c1", new BigDecimal("10"), CurrencyCode.TRY, "4111");
        PaymentRequest b = new PaymentRequest("c1", new BigDecimal("10"), CurrencyCode.TRY, "4111");

        assertNotEquals(a.getPaymentID(), b.getPaymentID());
    }

    @Test
    void amountIsRoundedAndMustBePositive() {
        assertEquals(new BigDecimal("10.13"),
                new PaymentRequest("c1", new BigDecimal("10.125"), CurrencyCode.TRY, "4111").getAmount());
        assertThrows(IllegalArgumentException.class,
                () -> new PaymentRequest("c1", BigDecimal.ZERO, CurrencyCode.TRY, "4111"));
    }

    @Test
    void amountThatRoundsToZeroIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new PaymentRequest("c1", new BigDecimal("0.004"), CurrencyCode.TRY, "4111"));
        assertEquals(new BigDecimal("0.01"),
                new PaymentRequest("c1", new BigDecimal("0.005"), CurrencyCode.TRY, "4111").getAmount());
    }
}
