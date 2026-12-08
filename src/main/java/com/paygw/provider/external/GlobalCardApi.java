package com.paygw.provider.external;

import java.util.Map;

/**
 * ADAPTER pattern - role: <b>Adaptee</b>.
 * <p>
 * Simulated card provider API: amount in cents, card data as a map, and the
 * outcome as a response code ("00", "07", "61") instead of exceptions.
 */
public class GlobalCardApi extends SimulatedApi {
    private int nextRef;

    public GlobalCardApi() {
        super();
        this.nextRef = 1;

    }

    public GlobalCardResponse charge(long amountInCents, String currencyCode, Map<String, String> cardData) {
        if (isUnavailable()) {
            return new GlobalCardResponse("61", null, "GlobalCard service is unavailable");
        }
        String number = cardData.get("number");
        if (number == null || number.endsWith("0007")) {
            return new GlobalCardResponse("07", null, "Do not honor");
        }
        return new GlobalCardResponse("00", "GC-" + nextRef++, "Approved");
    }

}
