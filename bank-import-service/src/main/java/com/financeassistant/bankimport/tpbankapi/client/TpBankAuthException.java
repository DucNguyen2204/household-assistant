package com.financeassistant.bankimport.tpbankapi.client;

public class TpBankAuthException extends TpBankApiException {

    public TpBankAuthException(String message) {
        super(message, 401);
    }
}
