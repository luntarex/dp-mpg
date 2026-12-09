package com.paygw.provider.external;

/** Common outage simulation for the fake provider APIs. */
public abstract class SimulatedApi implements SimulationControl {
    private boolean online;
    private int failuresLeft;

    public SimulatedApi() {
        this.online = true;
        this.failuresLeft = 0;
    }

    @Override
    public void setOnline(boolean online) {
        this.online = online;
    }

    @Override
    public boolean isOnline() {
        return online;
    }

    @Override
    public void forceNextFailures(int count) {
        this.failuresLeft = count;
    }

    protected boolean isUnavailable() {
        if (!online) {
            return true;
        }
        if (failuresLeft > 0) {
            failuresLeft--;
            return true;
        }
        return false;
    }
}
