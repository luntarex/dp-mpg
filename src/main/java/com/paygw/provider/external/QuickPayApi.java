package com.paygw.provider.external;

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
