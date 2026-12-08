package com.paygw.provider.adapter;

import com.paygw.provider.PaymentProvider;
import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.GlobalCardApi;
import com.paygw.provider.external.GlobalCardResponse;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * ADAPTER pattern - role: <b>Adapter</b> (object adapter, adaptee: {@link GlobalCardApi}).
 * <p>
 * Converts the amount to cents, the currency enum to a String and the card number
 * to a map. Maps response codes: "00" to SUCCESS, "07" to DECLINED, anything else
 * ("61" unavailable) to FAILED.
 */
public class GlobalCardAdapter implements PaymentProvider {
private final BigDecimal feeRate;
private static final Set<CurrencyCode> CURRENCIES = Set.of(CurrencyCode.TRY,CurrencyCode.USD,CurrencyCode.EUR);
private final GlobalCardApi api;

public GlobalCardAdapter(GlobalCardApi api,BigDecimal feeRate){
    this.api = api;
    this.feeRate = feeRate;
}
@Override
public PaymentResult pay(PaymentRequest request) {
    long cents = request.getAmount().movePointRight(2).longValueExact();
    String currencyCode = request.getCurrency().name();
    Map<String,String> cardData = Map.of("number",request.getCardNumber());
    System.out.println("[ADAPTER] " + request.getAmount() + " " + currencyCode + " -> " + cents + " cents");

    GlobalCardResponse response = api.charge(cents, currencyCode, cardData);
    PaymentStatus status = switch (response.getCode()) {
        case GlobalCardApi.APPROVED -> PaymentStatus.SUCCESS;
        case GlobalCardApi.DO_NOT_HONOR -> PaymentStatus.DECLINED;
        default -> PaymentStatus.FAILED;
    };
    return new PaymentResult(status,response.getRefID(),getName(),response.getMessage());
}
@Override
public String getName() {
    return ProviderType.GLOBALCARD.getDisplayName();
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
    return ProviderType.GLOBALCARD;
}
}
