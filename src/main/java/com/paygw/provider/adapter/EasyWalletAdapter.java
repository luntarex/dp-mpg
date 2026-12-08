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

public class EasyWalletAdapter implements PaymentProvider {
    private final BigDecimal fee_rate;
    private static final Set<CurrencyCode> CURRENCIES = Set.of(CurrencyCode.EUR, CurrencyCode.TRY);
    private final EasyWalletApi api;

    public EasyWalletAdapter(EasyWalletApi api, BigDecimal fee_rate) {
        this.fee_rate = fee_rate;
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
        return fee_rate;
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
