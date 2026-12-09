package com.paygw.strategy;

import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.PaymentProvider;
import com.paygw.provider.ProviderType;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Test double with a fixed name, fee and currency set. pay() is not used by strategy tests. */
class StubProvider implements PaymentProvider {

    private final ProviderType type;
    private final String name;
    private final BigDecimal feeRate;
    private final Set<CurrencyCode> currencies;

    StubProvider(ProviderType type, String feeRate, CurrencyCode first, CurrencyCode... rest) {
        this.type = type;
        this.name = type.getDisplayName();
        this.feeRate = new BigDecimal(feeRate);
        this.currencies = EnumSet.of(first, rest);
    }

    /** The three providers with the values from the project plan (section 1.4), in ProviderType order. */
    static List<PaymentProvider> projectProviders() {
        return List.of(
                new StubProvider(ProviderType.QUICKPAY, "0.020", CurrencyCode.TRY),
                new StubProvider(ProviderType.GLOBALCARD, "0.029",
                        CurrencyCode.TRY, CurrencyCode.USD, CurrencyCode.EUR),
                new StubProvider(ProviderType.EASYWALLET, "0.015",
                        CurrencyCode.TRY, CurrencyCode.EUR));
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        return new PaymentResult(PaymentStatus.SUCCESS, "STUB", name, "stub");
    }

    @Override public ProviderType getType() { return type; }
    @Override public String getName() { return name; }
    @Override public BigDecimal getFeeRate() { return feeRate; }
    @Override public Set<CurrencyCode> supportedCurrencies() { return currencies; }
}
