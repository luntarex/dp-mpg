package com.paygw.provider.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.external.QuickPayApi;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuickPayAdapterTest {

    /** Kaç kez çağrıldığını sayan API. */
    private static class CountingQuickPayApi extends QuickPayApi {
        int calls = 0;

        @Override
        public boolean sendPayment(String cardNo, double amountTL) {
            calls++;
            return super.sendPayment(cardNo, amountTL);
        }
    }

    private CountingQuickPayApi api;
    private QuickPayAdapter adapter;

    @BeforeEach
    void setUp() {
        api = new CountingQuickPayApi();
        adapter = new QuickPayAdapter(api, new BigDecimal("0.020"));
    }

    private PaymentRequest request(String amount, CurrencyCode currency) {
        return new PaymentRequest("c1", new BigDecimal(amount), currency, "4111111111111111");
    }

    @Test
    void approvedPaymentReturnsSuccess() {
        PaymentResult result = adapter.pay(request("1000", CurrencyCode.TRY));

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertTrue(result.getTransactionID().startsWith("QP-"));
    }

    @Test
    void unsupportedCurrencyIsDeclinedWithoutCallingApi() {
        PaymentResult result = adapter.pay(request("100", CurrencyCode.USD));

        assertEquals(PaymentStatus.DECLINED, result.getStatus());
        assertEquals(0, api.calls);
    }

    @Test
    void amountOverLimitIsDeclined() {
        PaymentResult result = adapter.pay(request("6000", CurrencyCode.TRY));

        assertEquals(PaymentStatus.DECLINED, result.getStatus());
    }

    @Test
    void unavailableServiceReturnsFailed() {
        api.setOnline(false);

        PaymentResult result = adapter.pay(request("1000", CurrencyCode.TRY));

        assertEquals(PaymentStatus.FAILED, result.getStatus());
    }
}
