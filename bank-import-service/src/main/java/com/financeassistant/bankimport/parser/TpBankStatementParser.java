package com.financeassistant.bankimport.parser;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class TpBankStatementParser implements StatementParser {

    private static final Logger log = LoggerFactory.getLogger(TpBankStatementParser.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public String bankName() {
        return "TPBank";
    }

    @Override
    public List<RawStatementRow> parse(byte[] pdfBytes) {
        List<RawStatementRow> rows = new ArrayList<>();
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            rows = parseText(stripper.getText(doc));
        } catch (IOException e) {
            log.error("Failed to parse TPBank PDF: {}", e.getMessage());
        }
        return rows;
    }

    List<RawStatementRow> parseText(String text) {
        List<RawStatementRow> rows = new ArrayList<>();
        String[] lines = text.split("\\n");

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;

            // Only process lines that start with DD/MM/YYYY
            if (!line.matches("^\\d{2}/\\d{2}/\\d{4}.*")) continue;

            // Collect continuation lines (description may span multiple lines)
            StringBuilder fullLine = new StringBuilder(line);
            while (i + 1 < lines.length) {
                String next = lines[i + 1].trim();
                if (next.isEmpty()
                        || next.matches("^\\d{2}/\\d{2}/\\d{4}.*")
                        || next.startsWith("T\u1ed5ng")   // Tổng
                        || next.startsWith("Tong")          // fallback without diacritics
                        || next.startsWith("Trang")
                        || next.startsWith("Transaction Date")
                        || next.startsWith("Ng\u00e0y")   // Ngày
                        || next.startsWith("Ngay")) {      // fallback without diacritics
                    break;
                }
                fullLine.append(" ").append(next);
                i++;
            }

            try {
                RawStatementRow row = parseLine(fullLine.toString());
                if (row != null) rows.add(row);
            } catch (Exception e) {
                log.debug("Skipping unparseable line: {}",
                        fullLine.toString().substring(0, Math.min(80, fullLine.length())));
            }
        }

        return rows;
    }

    private RawStatementRow parseLine(String line) {
        // Split on 2+ consecutive spaces to separate columns
        String[] parts = line.trim().split("\\s{2,}");
        if (parts.length < 3) return null;

        // Date is always the first token of parts[0]
        String datePart = parts[0].split("\\s+")[0];
        LocalDate date;
        try {
            date = LocalDate.parse(datePart, DATE_FMT);
        } catch (Exception e) {
            return null;
        }

        // If parts[1] is a time (HH:mm:ss), reference number is at parts[2]
        int refIdx = parts[1].matches("\\d{2}:\\d{2}:\\d{2}") ? 2 : 1;
        if (parts.length <= refIdx) return null;

        String reference = parts[refIdx];
        int descStart = refIdx + 1;
        if (descStart >= parts.length) return null;

        // Detect 1 or 2 trailing amount columns
        BigDecimal debit = null;
        BigDecimal credit = null;
        int descEnd = parts.length;

        BigDecimal lastAmt = parseAmountOrNull(parts[parts.length - 1]);
        if (lastAmt != null) {
            if (parts.length > descStart + 1) {
                // Second-to-last might be a debit column (possibly zero)
                BigDecimal secondLast = parseAmountOrNull(parts[parts.length - 2]);
                if (secondLast != null) {
                    debit = secondLast;
                    credit = lastAmt;
                    descEnd = parts.length - 2;
                } else {
                    debit = lastAmt;
                    descEnd = parts.length - 1;
                }
            } else {
                debit = lastAmt;
                descEnd = parts.length - 1;
            }
        }

        // Build description from middle columns
        StringBuilder desc = new StringBuilder();
        for (int i = descStart; i < descEnd; i++) {
            if (desc.length() > 0) desc.append(" ");
            desc.append(parts[i]);
        }

        // Determine type: credit column wins if positive, else debit
        BigDecimal amount;
        String type;
        if (credit != null && credit.compareTo(BigDecimal.ZERO) > 0) {
            amount = credit;
            type = "INCOME";
        } else if (debit != null && debit.compareTo(BigDecimal.ZERO) > 0) {
            amount = debit;
            type = "EXPENSE";
        } else {
            return null;
        }

        return new RawStatementRow(date, amount, type, desc.toString().trim(), reference);
    }

    /**
     * Parses a VND-formatted amount string where both '.' and ',' are thousand separators.
     * Returns BigDecimal (including zero) for valid numbers, null for non-numeric strings.
     */
    private BigDecimal parseAmountOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.replaceAll("[.,]", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
