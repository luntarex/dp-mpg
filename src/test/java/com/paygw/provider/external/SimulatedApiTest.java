package com.paygw.provider.external;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimulatedApiTest {

    @Test
    void isOnlineReflectsSetOnline() {
        SimulationControl api = new QuickPayApi();
        assertTrue(api.isOnline());

        api.setOnline(false);
        assertFalse(api.isOnline());

        api.setOnline(true);
        assertTrue(api.isOnline());
    }

    @Test
    void forcedFailuresDoNotChangeOnlineState() {
        SimulationControl api = new EasyWalletApi();
        api.forceNextFailures(2);

        assertTrue(api.isOnline());
    }
}
