package com.paygw.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paygw.gateway.TransactionHistory;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReportPrinterTest {

    @Test
    void formatReport_emptyList_saysNoTransactions() {
        assertEquals("No transactions yet.", ReportPrinter.formatReport(List.of()));
    }

    @Test
    void formatHistory_emptyList_saysNoTransactions() {
        assertEquals("No transactions yet.", ReportPrinter.formatHistory(List.of()));
    }

    @Test
    void formatReport_includesProviderNameAndTotals() {
        TransactionHistory.ProviderStats stats = new TransactionHistory.ProviderStats(
                "GlobalCard", 2, 1, 0, new java.math.BigDecimal("100.00"), new java.math.BigDecimal("2.90"));

        String report = ReportPrinter.formatReport(List.of(stats));

        assertTrue(report.contains("GlobalCard"));
        assertTrue(report.contains("100.00"));
    }
}
