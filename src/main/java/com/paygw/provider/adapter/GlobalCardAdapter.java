package com.paygw.provider.adapter;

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
 * TEMPLATE METHOD pattern - role: <b>ConcreteClass</b>.
 * <p>
 * Converts the amount to cents, the currency enum to a String and the card number
 * to a map. Maps response codes: {@code APPROVED} to SUCCESS, {@code DO_NOT_HONOR}
 * to DECLINED, anything else ({@code UNAVAILABLE}) to FAILED.
 */
public class GlobalCardAdapter extends AbstractProviderAdapter {
    private final GlobalCardApi api;

    public GlobalCardAdapter(GlobalCardApi api, BigDecimal feeRate) {
        super(ProviderType.GLOBALCARD, feeRate, Set.of(CurrencyCode.TRY, CurrencyCode.USD, CurrencyCode.EUR));
        this.api = api;
    }

    @Override
    protected PaymentResult doPay(PaymentRequest request) {
        long cents = request.getAmount().movePointRight(2).longValueExact();
        String currencyCode = request.getCurrency().name();
        Map<String, String> cardData = Map.of("number", request.getCardNumber());
        System.out.println("[ADAPTER] " + request.getAmount() + " " + currencyCode + " -> " + cents + " cents");

        GlobalCardResponse response = api.charge(cents, currencyCode, cardData);
        PaymentStatus status = switch (response.getCode()) {
            case GlobalCardApi.APPROVED -> PaymentStatus.SUCCESS;
            case GlobalCardApi.DO_NOT_HONOR -> PaymentStatus.DECLINED;
            default -> PaymentStatus.FAILED;   // UNAVAILABLE or an unknown code: technical error
        };
        return new PaymentResult(status, response.getRefID(), getName(), response.getMessage());
    }
}
