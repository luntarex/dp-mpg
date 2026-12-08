package com.paygw.provider.adapter;

import com.paygw.provider.PaymentProvider;
import com.paygw.model.CurrencyCode;
import com.paygw.model.PaymentRequest;
import com.paygw.model.PaymentResult;
import com.paygw.model.PaymentStatus;
import com.paygw.provider.ProviderType;
import com.paygw.provider.external.QuickPayApi;
import com.paygw.provider.external.QuickPayUnavailableException;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;


public class QuickPayAdapter implements PaymentProvider{
private final BigDecimal fee_rate;
private static final Set<CurrencyCode> CURRENCIES = Set.of(CurrencyCode.TRY);
private final QuickPayApi api;

public QuickPayAdapter(QuickPayApi api,BigDecimal fee_rate){
    this.api=api;
    this.fee_rate = fee_rate;
}


@Override
public PaymentResult pay(PaymentRequest request) {
    if(!CURRENCIES.contains(request.getCurrency())){
        return new PaymentResult(PaymentStatus.DECLINED, null, getName(),"QuickPay doesn't support " + request.getCurrency()); 
    }
    double amountTL = request.getAmountInTRY().doubleValue();
    System.out.println("[ADAPTER] " + request.getAmount() + " TRY -> " + amountTL + " (double)");
    try{
    boolean approved = api.sendPayment(request.getCardNumber(), amountTL);
    if(approved){
        return new PaymentResult(PaymentStatus.SUCCESS,"QP-" + UUID.randomUUID(),getName(),"Approved");
    }
    return new PaymentResult(PaymentStatus.DECLINED, null,getName(),"Declined by QuickPay (amount may exceed provider limit");
    }
    catch(QuickPayUnavailableException e){
    return new PaymentResult(PaymentStatus.FAILED, null, getName(),e.getMessage());
    }

}
@Override
public String getName() {
    return ProviderType.QUICKPAY.getDisplayName();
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
