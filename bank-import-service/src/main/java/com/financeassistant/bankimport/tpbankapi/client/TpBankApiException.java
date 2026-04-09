package com.financeassistant.bankimport.tpbankapi.client;

public class TpBankApiException extends RuntimeException {

    private final int statusCode;

    public TpBankApiException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
