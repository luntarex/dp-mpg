package com.paygw.decorator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.testutil.StubProvider;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RetryDecoratorTest {

    @Test
    void retriesOnFailedAndReturnsSuccessOnThirdAttempt() {
        StubProvider stub = new StubProvider("GlobalCard")
                .thenReturn(PaymentStatus.FAILED)
                .thenReturn(PaymentStatus.FAILED)
                .thenReturn(PaymentStatus.SUCCESS);
        RetryDecorator decorator = new RetryDecorator(stub, 3);
        PaymentRequest request = new PaymentRequest("c2", new BigDecimal("50"), CurrencyCode.USD, "4111111111111111");

        PaymentResult result = decorator.pay(request);

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertEquals(3, stub.getCallCount());
    }

    @Test
    void stopsAfterMaxAttemptsIfStillFailing() {
        StubProvider stub = new StubProvider("GlobalCard").defaultStatus(PaymentStatus.FAILED);
        RetryDecorator decorator = new RetryDecorator(stub, 3);
        PaymentRequest request = new PaymentRequest("c2", new BigDecimal("50"), CurrencyCode.USD, "4111111111111111");

        PaymentResult result = decorator.pay(request);

        assertEquals(PaymentStatus.FAILED, result.getStatus());
        assertEquals(3, stub.getCallCount());
    }

    @Test
    void doesNotRetryOnDeclined() {
        StubProvider stub = new StubProvider("QuickPay").defaultStatus(PaymentStatus.DECLINED);
        RetryDecorator decorator = new RetryDecorator(stub, 3);
        PaymentRequest request = new PaymentRequest("c2", new BigDecimal("6000"), CurrencyCode.TRY, "4111111111111111");

        PaymentResult result = decorator.pay(request);

        assertEquals(PaymentStatus.DECLINED, result.getStatus());
        assertEquals(1, stub.getCallCount());
    }

    @Test
    void doesNotRetryOnBlocked() {
        StubProvider stub = new StubProvider("QuickPay").defaultStatus(PaymentStatus.BLOCKED);
        RetryDecorator decorator = new RetryDecorator(stub, 3);
        PaymentRequest request = new PaymentRequest("c2", new BigDecimal("100"), CurrencyCode.TRY, "4111111111111111");

        PaymentResult result = decorator.pay(request);

        assertEquals(PaymentStatus.BLOCKED, result.getStatus());
        assertEquals(1, stub.getCallCount());
    }

    @Test
    void rejectsLessThanOneAttempt() {
        StubProvider stub = new StubProvider("GlobalCard");

        assertThrows(IllegalArgumentException.class, () -> new RetryDecorator(stub, 0));
    }
}
