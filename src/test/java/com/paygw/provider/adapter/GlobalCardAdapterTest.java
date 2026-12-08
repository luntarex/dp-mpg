package com.paygw.provider.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.external.GlobalCardApi;
import com.paygw.provider.external.GlobalCardResponse;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GlobalCardAdapterTest {

    /** API'ye gönderilen değerleri kaydeden API. */
    private static class RecordingGlobalCardApi extends GlobalCardApi {
        long lastCents;
        String lastCurrency;
        String lastCardNumber;

        @Override
        public GlobalCardResponse charge(long amountInCents, String currencyCode, Map<String, String> cardData) {
            lastCents = amountInCents;
            lastCurrency = currencyCode;
            lastCardNumber = cardData.get("number");
            return super.charge(amountInCents, currencyCode, cardData);
        }
    }

    private RecordingGlobalCardApi api;
    private GlobalCardAdapter adapter;

    @BeforeEach
    void setUp() {
        api = new RecordingGlobalCardApi();
        adapter = new GlobalCardAdapter(api, new BigDecimal("0.029"));
    }

    private PaymentRequest request(String amount, String cardNumber) {
        return new PaymentRequest("c1", new BigDecimal(amount), CurrencyCode.USD, cardNumber);
    }

    @Test
    void convertsRequestToApiFormat() {
        adapter.pay(request("12.34", "4111111111111111"));

        assertEquals(1234, api.lastCents);
        assertEquals("USD", api.lastCurrency);
        assertEquals("4111111111111111", api.lastCardNumber);
    }

    @Test
    void code00MapsToSuccess() {
        PaymentResult result = adapter.pay(request("50", "4111111111111111"));

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertTrue(result.getTransactionID().startsWith("GC-"));
    }

    @Test
    void code07MapsToDeclined() {
        PaymentResult result = adapter.pay(request("50", "4000000000000007"));

        assertEquals(PaymentStatus.DECLINED, result.getStatus());
    }

    @Test
    void code61MapsToFailed() {
        api.forceNextFailures(1);

        PaymentResult result = adapter.pay(request("50", "4111111111111111"));

        assertEquals(PaymentStatus.FAILED, result.getStatus());
    }
}
