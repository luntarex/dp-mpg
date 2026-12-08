package com.paygw.gateway;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import com.paygw.strategy.LowestFeeStrategy;
import com.paygw.strategy.PreferredProviderStrategy;
import com.paygw.provider.ProviderType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static com.paygw.model.PaymentStatus.BLOCKED;
import static com.paygw.model.PaymentStatus.DECLINED;
import static com.paygw.model.PaymentStatus.FAILED;
import static com.paygw.model.PaymentStatus.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentGatewayTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);

    private static PaymentRequest tryPayment() {
        return new PaymentRequest("c1", new BigDecimal("1000"), CurrencyCode.TRY, "4111111111111111");
    }

    private static PaymentGateway gateway(PaymentProvider... providers) {
        // LowestFee: cheaper provider (lower fee) is tried first
        return new PaymentGateway(List.of(providers), new LowestFeeStrategy(), CLOCK);
    }

    @Test
    void success_stopsAtFirstProvider() {
        ScriptedProvider cheap = ScriptedProvider.tryOnly("Cheap", "0.010", SUCCESS);
        ScriptedProvider expensive = ScriptedProvider.tryOnly("Expensive", "0.030", SUCCESS);

        PaymentResult result = gateway(expensive, cheap).process(tryPayment());

        assertEquals(SUCCESS, result.getStatus());
        assertEquals("Cheap", result.getProviderName());
        assertEquals(0, expensive.calls());
    }

    @Test
    void failed_failsOverToNextProvider_withSameRequest() {
        ScriptedProvider first = ScriptedProvider.tryOnly("First", "0.010", FAILED);
        ScriptedProvider second = ScriptedProvider.tryOnly("Second", "0.020", SUCCESS);
        PaymentRequest request = tryPayment();

        PaymentResult result = gateway(first, second).process(request);

        assertEquals(SUCCESS, result.getStatus());
        assertEquals("Second", result.getProviderName());
        // same object -> same paymentID, so fraud counts it once
        assertSame(request, first.received.get(0));
        assertSame(request, second.received.get(0));
    }

    @Test
    void declined_doesNotFailOver() {
        ScriptedProvider first = ScriptedProvider.tryOnly("First", "0.010", DECLINED);
        ScriptedProvider second = ScriptedProvider.tryOnly("Second", "0.020", SUCCESS);

        PaymentResult result = gateway(first, second).process(tryPayment());

        assertEquals(DECLINED, result.getStatus());
        assertEquals(0, second.calls());
    }

    @Test
    void blocked_doesNotFailOver() {
        ScriptedProvider first = ScriptedProvider.tryOnly("First", "0.010", BLOCKED);
        ScriptedProvider second = ScriptedProvider.tryOnly("Second", "0.020", SUCCESS);

        PaymentResult result = gateway(first, second).process(tryPayment());

        assertEquals(BLOCKED, result.getStatus());
        assertEquals(0, second.calls());
    }

    @Test
    void allFailed_returnsFailedWithMessage() {
        ScriptedProvider first = ScriptedProvider.tryOnly("First", "0.010", FAILED);
        ScriptedProvider second = ScriptedProvider.tryOnly("Second", "0.020", FAILED);

        PaymentResult result = gateway(first, second).process(tryPayment());

        assertEquals(FAILED, result.getStatus());
        assertTrue(result.getMessage().startsWith("all providers failed"));
        assertEquals(1, first.calls());
        assertEquals(1, second.calls());
    }

    @Test
    void noProviderSupportsCurrency_returnsDeclined_andRecordsNothing() {
        PaymentGateway gw = gateway(ScriptedProvider.tryOnly("TryOnly", "0.010", SUCCESS));
        PaymentRequest usd = new PaymentRequest("c1", new BigDecimal("10"), CurrencyCode.USD, "4111111111111111");

        PaymentResult result = gw.process(usd);

        assertEquals(DECLINED, result.getStatus());
        assertNull(result.getProviderName());
        assertTrue(gw.getHistory().getEntries().isEmpty());
    }

    @Test
    void setStrategy_changesWhichProviderIsUsed() {
        ScriptedProvider cheap = ScriptedProvider.tryOnly("EasyWallet", "0.015", SUCCESS).asType(ProviderType.EASYWALLET);
        ScriptedProvider global = ScriptedProvider.all("GlobalCard", "0.029", SUCCESS).asType(ProviderType.GLOBALCARD);
        PaymentGateway gw = gateway(cheap, global);

        assertEquals("EasyWallet", gw.process(tryPayment()).getProviderName());

        gw.setStrategy(new PreferredProviderStrategy(ProviderType.GLOBALCARD));
        assertEquals("GlobalCard", gw.process(tryPayment()).getProviderName());
    }

    @Test
    void history_recordsEveryProviderAttempt() {
        ScriptedProvider first = ScriptedProvider.tryOnly("First", "0.010", FAILED);
        ScriptedProvider second = ScriptedProvider.tryOnly("Second", "0.020", SUCCESS);
        PaymentGateway gw = gateway(first, second);
        PaymentRequest request = tryPayment();

        gw.process(request);

        List<TransactionHistory.Entry> entries = gw.getHistory().getEntries();
        assertEquals(2, entries.size());
        assertEquals("First", entries.get(0).providerName());
        assertEquals(FAILED, entries.get(0).status());
        assertEquals("Second", entries.get(1).providerName());
        assertEquals(SUCCESS, entries.get(1).status());
        assertEquals(request.getPaymentID(), entries.get(1).paymentID());
    }
}
