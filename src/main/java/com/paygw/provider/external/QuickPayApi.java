package com.paygw.provider.external;

/**
 * ADAPTER pattern - role: <b>Adaptee</b>.
 * <p>
 * Simulated legacy provider API: {@code double} amount in TL, returns {@code false}
 * when declined and throws {@link QuickPayUnavailableException} when unreachable.
 */
public class QuickPayApi extends SimulatedApi{
private static final double TL_LIMIT = 5000.0;

public QuickPayApi(){
    super();
}
public boolean sendPayment(String cardNo,double TLamount) throws QuickPayUnavailableException {
    if(isUnavailable()){
     throw new QuickPayUnavailableException("QuickPay service is unavailable");
    }
    
    return TLamount <= TL_LIMIT;
}


}
