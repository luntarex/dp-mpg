package com.paygw.provider.external;

public interface SimulationControl {
    void setOnline(boolean online);
    void forceNextFailures(int count);

}
