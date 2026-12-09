package com.paygw.provider.external;

/** Lets the demo and the tests simulate provider outages. */
public interface SimulationControl {
    void setOnline(boolean online);

    boolean isOnline();

    void forceNextFailures(int count);
}
