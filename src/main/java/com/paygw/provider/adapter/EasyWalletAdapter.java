package com.paygw.provider.adapter;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.EasyWalletApi;
import com.paygw.provider.external.WalletException;
import java.math.BigDecimal;
import java.util.Set;

/**
 * ADAPTER pattern - role: <b>Adapter</b> (object adapter, adaptee: {@link EasyWalletApi}).
 * <p>
 * Uses the card number as the wallet ID and converts the amount to TRY.
 * Maps {@link WalletException}: retryable to FAILED, otherwise DECLINED.
 */
public class EasyWalletAdapter implements PaymentProvider {
    private final BigDecimal feeRate;
    private static final Set<CurrencyCode> CURRENCIES = Set.of(CurrencyCode.EUR, CurrencyCode.TRY);
    private final EasyWalletApi api;

    public EasyWalletAdapter(EasyWalletApi api, BigDecimal feeRate) {
        this.feeRate = feeRate;
        this.api = api;
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        if (!CURRENCIES.contains(request.getCurrency())) {
            return new PaymentResult(PaymentStatus.DECLINED, null, getName(),
                    "EasyWallet does not support " + request.getCurrency());
        }
        BigDecimal amountInTRY = request.getAmountInTRY();
        System.out.println("[ADAPTER] " + request.getAmount() + " " + request.getCurrency()
                + " -> " + amountInTRY + " TRY");

        try {
            String ref = api.transfer(request.getCardNumber(), amountInTRY);
            return new PaymentResult(PaymentStatus.SUCCESS, ref, getName(), "Approved");
        } catch (WalletException e) {
            PaymentStatus status = e.isRetryable() ? PaymentStatus.FAILED : PaymentStatus.DECLINED;
            return new PaymentResult(status, null, getName(), e.getMessage());

        }
    }

    @Override
    public BigDecimal getFeeRate() {
        return feeRate;
    }

    @Override
    public String getName() {
        return ProviderType.EASYWALLET.getDisplayName();
    }

    @Override
    public Set<CurrencyCode> supportedCurrencies() {
        return CURRENCIES;
    }
}
