package com.paygw.provider;

/** The payment providers of the system. Identifies a provider; the display name is only for output. */
public enum ProviderType {
    QUICKPAY("QuickPay"),
    GLOBALCARD("GlobalCard"),
    EASYWALLET("EasyWallet");

    private final String displayName;

    ProviderType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
