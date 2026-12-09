package com.paygw.provider.external;

import java.util.Map;

/**
 * ADAPTER pattern - role: <b>Adaptee</b>.
 * <p>
 * Simulated card provider API: amount in cents, card data as a map, and the
 * outcome as a response code instead of exceptions.
 */
public class GlobalCardApi extends SimulatedApi {
    /** Response code: payment approved. */
    public static final String APPROVED = "00";
    /** Response code: card declined by the issuer. */
    public static final String DO_NOT_HONOR = "07";
    /** Response code: service unavailable (technical error). */
    public static final String UNAVAILABLE = "61";

    private int nextRef;

    public GlobalCardApi() {
        super();
        this.nextRef = 1;
    }

    public GlobalCardResponse charge(long amountInCents, String currencyCode, Map<String, String> cardData) {
        if (isUnavailable()) {
            return new GlobalCardResponse(UNAVAILABLE, null, "GlobalCard service is unavailable");
        }
        String number = cardData.get("number");
        if (number == null || number.endsWith("0007")) {
            return new GlobalCardResponse(DO_NOT_HONOR, null, "Do not honor");
        }
        return new GlobalCardResponse(APPROVED, "GC-" + nextRef++, "Approved");
    }
}
