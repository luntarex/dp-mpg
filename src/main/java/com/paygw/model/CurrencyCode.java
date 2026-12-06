package com.paygw.model;
import java.math.BigDecimal;

public enum CurrencyCode{
    TRY("1"),
    USD("51"),
    EUR("55");

    private final BigDecimal rateToTRY;

    private CurrencyCode(String rateToTRY){
        this.rateToTRY = new BigDecimal(rateToTRY);
    }

    public BigDecimal toTRY(BigDecimal amount){
        return amount.multiply(rateToTRY);
    }

}