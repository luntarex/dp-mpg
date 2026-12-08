package com.paygw.cli;

import com.paygw.model.PaymentResult;

/** Formats a PaymentResult as one readable line for the console. */
final class ResultPrinter {

    private ResultPrinter() {
    }

    static String format(PaymentResult result) {
        StringBuilder sb = new StringBuilder("  => ").append(result.getStatus());
        if (result.getProviderName() != null) {
            sb.append(" via ").append(result.getProviderName());
        }
        if (result.getTransactionID() != null) {
            sb.append(" (tx ").append(result.getTransactionID()).append(")");
        }
        if (!result.isSuccess() && result.getMessage() != null) {
            sb.append(" - ").append(result.getMessage());
        }
        return sb.toString();
    }
}
