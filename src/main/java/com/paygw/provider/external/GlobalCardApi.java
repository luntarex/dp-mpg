package com.paygw.provider.external;

import java.util.Map;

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
