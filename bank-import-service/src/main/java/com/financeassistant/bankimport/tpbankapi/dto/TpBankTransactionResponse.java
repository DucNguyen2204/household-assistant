package com.financeassistant.bankimport.tpbankapi.dto;

import java.util.List;

public record TpBankTransactionResponse(List<TpBankTransactionInfo> transactionInfos) {}
