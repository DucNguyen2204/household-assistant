package com.financeassistant.bankimport.parser;

import java.util.List;

public interface StatementParser {
    List<RawStatementRow> parse(byte[] pdfBytes);
    String bankName();
}
