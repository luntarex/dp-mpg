package com.paygw.provider.adapter;

import com.paygw.provider.PaymentProvider;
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
 * <p>
 * Converts {@code BigDecimal} to {@code double}, rejects non-TRY payments without calling
 * the API, maps {@code true/false} to SUCCESS/DECLINED and
 * {@link QuickPayUnavailableException} to FAILED. Generates its own transaction ID.
 */
public class QuickPayAdapter implements PaymentProvider {
    private final BigDecimal feeRate;
    private static final Set<CurrencyCode> CURRENCIES = Set.of(CurrencyCode.TRY);
    private final QuickPayApi api;

    public QuickPayAdapter(QuickPayApi api, BigDecimal feeRate) {
        this.api = api;
        this.feeRate = feeRate;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        if (!CURRENCIES.contains(request.getCurrency())) {
            return PaymentResult.declined(getName(), "QuickPay doesn't support " + request.getCurrency());
        }
        double amountTL = request.getAmountInTRY().doubleValue();
        System.out.println("[ADAPTER] " + request.getAmount() + " TRY -> " + amountTL + " (double)");
        try {
            boolean approved = api.sendPayment(request.getCardNumber(), amountTL);
            if (approved) {
                return PaymentResult.success("QP-" + UUID.randomUUID(), getName());
            }
            return PaymentResult.declined(getName(), "Declined by QuickPay (amount may exceed provider limit)");
        } catch (QuickPayUnavailableException e) {
            return PaymentResult.failed(getName(), e.getMessage());
        }
    }

    @Override
    public String getName() {
        return ProviderType.QUICKPAY.getDisplayName();
    }

    @Override
    public BigDecimal getFeeRate() {
        return feeRate;
    }

    @Override
    public Set<CurrencyCode> supportedCurrencies() {
        return CURRENCIES;
    }

    @Override
    public ProviderType getType() {
        return ProviderType.QUICKPAY;
    }
}
