package com.paygw.gateway;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionHistoryTest {

    private final TransactionHistory history =
            new TransactionHistory(Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC));
    private final ScriptedProvider global = ScriptedProvider.all("GlobalCard", "0.029");

    private void add(String amount, CurrencyCode currency, PaymentStatus status) {
        PaymentRequest r = new PaymentRequest("c1", new BigDecimal(amount), currency, "4111111111111111");
        history.record(r, global, new PaymentResult(status, "TX", "GlobalCard", "test"));
    }

    @Test
    void report_countsAttemptsSuccessesAndBlocked() {
        add("100", CurrencyCode.TRY, PaymentStatus.SUCCESS);
        add("100", CurrencyCode.TRY, PaymentStatus.FAILED);
        add("100", CurrencyCode.TRY, PaymentStatus.DECLINED);
        add("100", CurrencyCode.TRY, PaymentStatus.SUCCESS);
        add("100", CurrencyCode.TRY, PaymentStatus.BLOCKED);

        TransactionHistory.ProviderStats s = history.report().get(0);

        assertEquals(4, s.attempts());          // BLOCKED is not counted as an attempt
        assertEquals(2, s.successes());
        assertEquals(1, s.blockedByFraud());
        assertEquals(new BigDecimal("50.0"), s.successRatePercent());
    }

    @Test
    void report_totalsOnlySuccess_convertedToTry() {
        add("100", CurrencyCode.USD, PaymentStatus.SUCCESS);   // 100 * 51 = 5100 TRY
        add("1000", CurrencyCode.TRY, PaymentStatus.SUCCESS);  // 1000 TRY
        add("999", CurrencyCode.TRY, PaymentStatus.FAILED);    // not counted

        TransactionHistory.ProviderStats s = history.report().get(0);

        assertEquals(new BigDecimal("6100.00"), s.totalAmountTRY());
        assertEquals(new BigDecimal("176.90"), s.totalFeeTRY());   // 6100 * 0.029
    }

    @Test
    void emptyHistory_hasEmptyReport() {
        assertTrue(history.report().isEmpty());
        assertEquals("No transactions yet.", history.formatReport());
    }

    @Test
    void entries_cannotBeModifiedFromOutside() {
        add("100", CurrencyCode.TRY, PaymentStatus.SUCCESS);
        List<TransactionHistory.Entry> entries = history.getEntries();
        try {
            entries.clear();
            throw new AssertionError("list should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            assertEquals(1, history.getEntries().size());
        }
    }
}
