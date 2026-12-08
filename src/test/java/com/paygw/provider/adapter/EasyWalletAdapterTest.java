package com.paygw.provider.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.external.EasyWalletApi;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EasyWalletAdapterTest {

    /** API'ye gönderilen tutarı kaydeden API. */
    private static class RecordingEasyWalletApi extends EasyWalletApi {
        BigDecimal lastAmount;

        @Override
        public String transfer(String walletID, BigDecimal amountInTRY) {
            lastAmount = amountInTRY;
            return super.transfer(walletID, amountInTRY);
        }
    }

    private RecordingEasyWalletApi api;
    private EasyWalletAdapter adapter;

    @BeforeEach
    void setUp() {
        api = new RecordingEasyWalletApi();
        adapter = new EasyWalletAdapter(api, new BigDecimal("0.015"));
    }

    private PaymentRequest request(String amount, CurrencyCode currency) {
        return new PaymentRequest("c1", new BigDecimal(amount), currency, "wallet-1");
    }

    @Test
    void convertsEurToTry() {
        adapter.pay(request("100", CurrencyCode.EUR));

        assertEquals(0, new BigDecimal("5500").compareTo(api.lastAmount));
    }

    @Test
    void retryableErrorIsFailedThenNextCallSucceeds() {
        api.forceNextFailures(1);

        PaymentResult first = adapter.pay(request("1000", CurrencyCode.TRY));
        PaymentResult second = adapter.pay(request("1000", CurrencyCode.TRY));

        assertEquals(PaymentStatus.FAILED, first.getStatus());
        assertEquals(PaymentStatus.SUCCESS, second.getStatus());
    }

    @Test
    void amountOverLimitIsDeclined() {
        PaymentResult result = adapter.pay(request("60000", CurrencyCode.TRY));

        assertEquals(PaymentStatus.DECLINED, result.getStatus());
    }

    @Test
    void unsupportedCurrencyIsDeclined() {
        PaymentResult result = adapter.pay(request("100", CurrencyCode.USD));

        assertEquals(PaymentStatus.DECLINED, result.getStatus());
    }
}
