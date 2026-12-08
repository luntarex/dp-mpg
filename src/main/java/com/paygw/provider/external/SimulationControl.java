package com.paygw.provider.external;

public interface SimulationControl {
    void setOnline(boolean online);
    void forceNextFailures(int count);

    /** The simulated online/offline state, the single source of truth for it. */
    boolean isOnline();
}
