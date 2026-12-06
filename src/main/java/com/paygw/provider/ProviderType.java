package com.paygw.provider;

public enum ProviderType {
    QUICKPAY("QuickPay"),
    GLOBALCARD("GlobalCard"),
    EASYWALLET("EasyWallet");

    private final String displayName;

    private ProviderType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

}
