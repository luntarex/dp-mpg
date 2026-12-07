package com.paygw.provider.external;

public class WalletException extends RuntimeException{
    private final boolean retryable;
    public WalletException(String message,boolean retryable){
        super(message);
        this.retryable = retryable;
    }
    public boolean isRetryable(){
        return retryable;
    }

}
