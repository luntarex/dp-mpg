package com.paygw.provider.external;

/** Response of {@link GlobalCardApi#charge}: a code (see the constants in {@link GlobalCardApi}), a reference and a message. */
public class GlobalCardResponse {
    private final String code;
    private final String refID;
    private final String message;

    public GlobalCardResponse(String code, String refID, String message) {
        this.code = code;
        this.refID = refID;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getRefID() {
        return refID;
    }

    public String getMessage() {
        return message;
    }
}
