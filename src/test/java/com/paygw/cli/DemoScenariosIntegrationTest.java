package com.paygw.cli;

import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.io.PrintStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static com.paygw.model.PaymentStatus.BLOCKED;
import static com.paygw.model.PaymentStatus.DECLINED;
import static com.paygw.model.PaymentStatus.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * End-to-end test of the whole system (proxy, gateway, strategies, decorators, adapters, fake APIs)
 * built by SystemAssembler. Guarantees that the video demo gives the expected results.
 */
class DemoScenariosIntegrationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);
    private static final PrintStream SILENT = new PrintStream(OutputStream.nullOutputStream());

    private static List<PaymentResult> runFresh(int scenario) {
        return new DemoScenarios(CLOCK, SILENT).run(scenario);
    }

    private static void assertResult(PaymentResult r, PaymentStatus status, String provider) {
        assertEquals(status, r.getStatus(), "status (" + r.getMessage() + ")");
        assertEquals(provider, r.getProviderName(), "provider");
    }

    @Test void scenario1_lowestFee() { assertResult(runFresh(1).get(0), SUCCESS, "EasyWallet"); }

    @Test void scenario2_usd() { assertResult(runFresh(2).get(0), SUCCESS, "GlobalCard"); }

    @Test void scenario3_strategyChange() { assertResult(runFresh(3).get(0), SUCCESS, "QuickPay"); }

    @Test void scenario4_retry() { assertResult(runFresh(4).get(0), SUCCESS, "GlobalCard"); }

    @Test void scenario5_failover() { assertResult(runFresh(5).get(0), SUCCESS, "QuickPay"); }

    @Test void scenario6_declinedNoFailover() { assertResult(runFresh(6).get(0), DECLINED, "QuickPay"); }

    @Test void scenario7_fraudAmount() { assertEquals(BLOCKED, runFresh(7).get(0).getStatus()); }

    @Test void scenario8_fraudBlacklist() { assertEquals(BLOCKED, runFresh(8).get(0).getStatus()); }

    @Test
    void scenario9_velocity() {
        List<PaymentResult> r = runFresh(9);
        assertEquals(List.of(SUCCESS, SUCCESS, SUCCESS, BLOCKED), statuses(r));
    }

    @Test
    void scenario10_dailyLimit() {
        List<PaymentResult> r = runFresh(10);
        assertEquals(List.of(SUCCESS, SUCCESS, BLOCKED), statuses(r));
        assertEquals(null, r.get(2).getProviderName());   // blocked by the proxy, no provider reached
    }

    @Test
    void scenario11_unregistered() {
        PaymentResult r = runFresh(11).get(0);
        assertEquals(BLOCKED, r.getStatus());
        assertEquals(null, r.getProviderName());
    }

    @Test
    void scenario12_roundRobin() {
        List<PaymentResult> r = runFresh(12);
        assertEquals(List.of("QuickPay", "GlobalCard", "EasyWallet"), providers(r));
    }

    @Test
    void allScenarios_inOneSession_giveSameResults() {
        // like pressing "A" in demo mode: scenarios must not affect each other
        DemoScenarios demo = new DemoScenarios(CLOCK, SILENT);
        for (int i = 1; i <= DemoScenarios.SCENARIO_COUNT; i++) {
            List<PaymentResult> together = demo.run(i);
            List<PaymentResult> alone = runFresh(i);
            assertEquals(statuses(alone), statuses(together), "scenario " + i);
            assertEquals(providers(alone), providers(together), "scenario " + i);
        }
    }

    private static List<PaymentStatus> statuses(List<PaymentResult> results) {
        List<PaymentStatus> s = new ArrayList<>();
        for (PaymentResult r : results) {
            s.add(r.getStatus());
        }
        return s;
    }

    private static List<String> providers(List<PaymentResult> results) {
        List<String> s = new ArrayList<>();
        for (PaymentResult r : results) {
            s.add(r.getProviderName());
        }
        return s;
    }
}
