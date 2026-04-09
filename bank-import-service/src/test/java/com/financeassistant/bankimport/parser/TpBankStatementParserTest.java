package com.financeassistant.bankimport.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TpBankStatementParserTest {

    private TpBankStatementParser parser;

    @BeforeEach
    void setUp() {
        parser = new TpBankStatementParser();
    }

    @Test
    void parsesDebitRowCorrectly() {
        String text = "01/03/2026  15:55:00  407V009260613046  NGUYEN NGOC DUC chuyen tien  976,000\n";
        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSize(1);
        RawStatementRow row = rows.get(0);
        assertThat(row.date()).isEqualTo(LocalDate.of(2026, 3, 1));
        assertThat(row.amount()).isEqualByComparingTo(new BigDecimal("976000"));
        assertThat(row.type()).isEqualTo("EXPENSE");
        assertThat(row.importReference()).isEqualTo("407V009260613046");
        assertThat(row.description()).contains("NGUYEN NGOC DUC chuyen tien");
    }

    @Test
    void parsesCreditRowCorrectly() {
        // Two amounts: debit column empty (non-numeric placeholder) then credit
        String text = "15/03/2026  09:30:00  FT26074123456789  CONG TY ABC tra luong  0  5.000.000\n";
        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSize(1);
        RawStatementRow row = rows.get(0);
        assertThat(row.type()).isEqualTo("INCOME");
        assertThat(row.amount()).isEqualByComparingTo(new BigDecimal("5000000"));
    }

    @Test
    void skipsHeaderLines() {
        String text = "Ngay thuc hien  So tham chieu  Mo ta  No  Co\n"
                + "Transaction Date  Reference  Description  Debit  Credit\n"
                + "01/03/2026  10:00:00  REF001  Test transaction  100,000\n";
        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSize(1);
    }

    @Test
    void skipsFooterLines() {
        String text = "01/03/2026  10:00:00  REF001  Test transaction  100,000\n"
                + "Tong phat sinh No: 976,000\n"
                + "Trang so 1\n";
        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSize(1);
    }

    @Test
    void handlesMultiLineDescription() {
        // Continuation line carries the amount (double-space before amount preserves column split)
        String text = "01/03/2026  10:00:00  REF001  CHUYEN KHOAN\n"
                + "NOI DUNG: tra tien hang thang 3  100,000\n"
                + "02/03/2026  11:00:00  REF002  Other transaction  200,000\n";
        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSizeGreaterThanOrEqualTo(1);
        RawStatementRow first = rows.get(0);
        assertThat(first.description()).contains("NOI DUNG");
    }

    @Test
    void parsesVndAmountsWithDotThousandSeparators() {
        // 976.000 with dots as thousand separators
        String text = "01/03/2026  15:55:00  REF001  Description here  976.000\n";
        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).amount()).isEqualByComparingTo(new BigDecimal("976000"));
    }

    @Test
    void returnsEmptyListForEmptyInput() {
        List<RawStatementRow> rows = parser.parseText("");
        assertThat(rows).isEmpty();
    }

    @Test
    void returnsEmptyListForNonTransactionText() {
        String text = "This is just some random text\nNo dates here\nJust words\n";
        List<RawStatementRow> rows = parser.parseText(text);
        assertThat(rows).isEmpty();
    }

    @Test
    void parsesFullSampleWithFiveTransactions() {
        String text = "01/03/2026  08:00:00  REF001  Mua cafe  50,000\n"
                + "05/03/2026  12:30:00  REF002  Sieu thi Big C  350,000\n"
                + "10/03/2026  09:00:00  FT26069001  Cong ty XYZ tra luong  0  15.000.000\n"
                + "15/03/2026  14:00:00  REF003  Tien dien EVN  450,000\n"
                + "20/03/2026  18:00:00  REF004  Nha hang ABC  280,000\n";

        List<RawStatementRow> rows = parser.parseText(text);

        assertThat(rows).hasSize(5);

        // salary is income
        RawStatementRow salary = rows.stream()
                .filter(r -> r.importReference().equals("FT26069001"))
                .findFirst()
                .orElseThrow();
        assertThat(salary.type()).isEqualTo("INCOME");
        assertThat(salary.amount()).isEqualByComparingTo(new BigDecimal("15000000"));

        // expense rows
        long expenseCount = rows.stream().filter(r -> r.type().equals("EXPENSE")).count();
        assertThat(expenseCount).isEqualTo(4);
    }
}
