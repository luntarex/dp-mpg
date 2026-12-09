package com.paygw.provider.external;

/** Thrown by {@link QuickPayApi} when the service cannot be reached. */
public class QuickPayUnavailableException extends RuntimeException {
    public QuickPayUnavailableException(String message) {
        super(message);
    }
}
