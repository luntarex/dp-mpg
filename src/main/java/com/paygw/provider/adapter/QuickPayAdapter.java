package com.paygw.provider.adapter;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.QuickPayApi;
import com.paygw.provider.external.QuickPayUnavailableException;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * ADAPTER pattern - role: <b>Adapter</b> (object adapter, adaptee: {@link QuickPayApi}).
 * TEMPLATE METHOD pattern - role: <b>ConcreteClass</b>.
 * <p>
 * Accepts only TRY (non-TRY payments are rejected by the base class without calling
 * the API). Converts {@code BigDecimal} to {@code double}, maps {@code true/false} to
 * SUCCESS/DECLINED and {@link QuickPayUnavailableException} to FAILED. Generates its
 * own transaction ID, because the API does not return one.
 */
public class QuickPayAdapter extends AbstractProviderAdapter {
    private final QuickPayApi api;

    public QuickPayAdapter(QuickPayApi api, BigDecimal feeRate) {
        super(ProviderType.QUICKPAY, feeRate, Set.of(CurrencyCode.TRY));
        this.api = api;
    }

    @Override
    protected PaymentResult doPay(PaymentRequest request) {
        double amountTL = request.getAmountInTRY().doubleValue();
        System.out.println("[ADAPTER] " + request.getAmount() + " TRY -> " + amountTL + " (double)");
        try {
            if (api.sendPayment(request.getCardNumber(), amountTL)) {
                return PaymentResult.success("QP-" + UUID.randomUUID(), getName());
            }
            return PaymentResult.declined(getName(), "Declined by QuickPay (amount may exceed provider limit)");
        } catch (QuickPayUnavailableException e) {
            return PaymentResult.failed(getName(), e.getMessage());
        }
    }
}
