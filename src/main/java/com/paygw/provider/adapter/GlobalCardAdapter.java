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

public class GlobalCardAdapter implements PaymentProvider {
private final BigDecimal fee_rate;
private static final Set<CurrencyCode> CURRENCIES = Set.of(CurrencyCode.TRY,CurrencyCode.USD,CurrencyCode.EUR);
private final GlobalCardApi api;

public GlobalCardAdapter(GlobalCardApi api,BigDecimal fee_rate){
    this.api = api;
    this.fee_rate = fee_rate;
}
@Override
public PaymentResult pay(PaymentRequest request) {
    long cents = request.getAmount().movePointRight(2).longValueExact();
    String currencyCode = request.getCurrency().name();
    Map<String,String> cardData = Map.of("number",request.getCardNumber());
    System.out.println("[ADAPTER] " + request.getAmount() + " " + currencyCode + " -> " + cents + " cents");

    GlobalCardResponse response = api.charge(cents, currencyCode, cardData);
    PaymentStatus status;
    switch(response.getCode()){
        case "00":
            status = PaymentStatus.SUCCESS;
            break;
        case "07":
            status = PaymentStatus.DECLINED;
            break;
        default:
            status = PaymentStatus.FAILED;
            break;
    }
    return new PaymentResult(status,response.getRefID(),getName(),response.getMessage());
}
@Override
public String getName() {
    return ProviderType.GLOBALCARD.getDisplayName();
}
@Override
public BigDecimal getFeeRate() {
    return fee_rate;
}
@Override
public Set<CurrencyCode> supportedCurrencies() {
    return CURRENCIES;
}
}
