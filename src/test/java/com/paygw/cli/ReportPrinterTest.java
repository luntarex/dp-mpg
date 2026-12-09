package com.paygw.cli;

import com.paygw.gateway.TransactionHistory;
import com.paygw.model.CurrencyCode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static com.paygw.model.PaymentStatus.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportPrinterTest {

    @Test
    void emptyDataPrintsAMessage() {
        assertEquals(ReportPrinter.EMPTY, ReportPrinter.report(List.of()));
        assertEquals(ReportPrinter.EMPTY, ReportPrinter.history(List.of()));
    }

    @Test
    void reportTableContainsEveryProvider() {
        String table = ReportPrinter.report(List.of(
                new TransactionHistory.ProviderStats("QuickPay", 2, 1, 0, new BigDecimal("100.00"), new BigDecimal("2.00")),
                new TransactionHistory.ProviderStats("GlobalCard", 1, 1, 1, new BigDecimal("50.00"), new BigDecimal("1.45"))));

        assertTrue(table.contains("QuickPay"));
        assertTrue(table.contains("GlobalCard"));
        assertTrue(table.contains("50.0"));   // QuickPay success rate
    }

    @Test
    void historyTableShortensThePaymentId() {
        TransactionHistory.Entry e = new TransactionHistory.Entry(Instant.EPOCH, "1234567890abcdef", "c1",
                new BigDecimal("10.00"), CurrencyCode.TRY, new BigDecimal("10.00"), "QuickPay",
                new BigDecimal("0.020"), SUCCESS, "ok");

        String table = ReportPrinter.history(List.of(e));

        assertTrue(table.contains("12345678 "));
        assertTrue(!table.contains("1234567890abcdef"));
    }
}
