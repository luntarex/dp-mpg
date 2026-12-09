package com.paygw.provider.adapter;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.EasyWalletApi;
import com.paygw.provider.external.WalletException;
import java.math.BigDecimal;
import java.util.Set;

/**
 * ADAPTER pattern - role: <b>Adapter</b> (object adapter, adaptee: {@link EasyWalletApi}).
 * TEMPLATE METHOD pattern - role: <b>ConcreteClass</b>.
 * <p>
 * Uses the card number as the wallet ID and converts the amount to TRY.
 * Maps {@link WalletException}: retryable to FAILED, otherwise DECLINED.
 */
public class EasyWalletAdapter extends AbstractProviderAdapter {
    private final EasyWalletApi api;

    public EasyWalletAdapter(EasyWalletApi api, BigDecimal feeRate) {
        super(ProviderType.EASYWALLET, feeRate, Set.of(CurrencyCode.EUR, CurrencyCode.TRY));
        this.api = api;
    }

    @Override
    protected PaymentResult doPay(PaymentRequest request) {
        BigDecimal amountInTRY = request.getAmountInTRY();
        System.out.println("[ADAPTER] " + request.getAmount() + " " + request.getCurrency()
                + " -> " + amountInTRY + " TRY");
        try {
            String ref = api.transfer(request.getCardNumber(), amountInTRY);
            return PaymentResult.success(ref, getName());
        } catch (WalletException e) {
            return e.isRetryable()
                    ? PaymentResult.failed(getName(), e.getMessage())
                    : PaymentResult.declined(getName(), e.getMessage());
        }
    }
}
