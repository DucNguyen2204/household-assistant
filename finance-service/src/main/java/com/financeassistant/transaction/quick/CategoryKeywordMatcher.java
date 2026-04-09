package com.financeassistant.transaction.quick;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.transaction.dto.ParseResponse;

/**
 * Parses Vietnamese shorthand expense strings like "35k grab" or "2.5m rent"
 * into structured ParseResponse with amount, description, and suggested category.
 */
@Component
@RequiredArgsConstructor
public class CategoryKeywordMatcher {

    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile("^(\\d+(?:[.,]\\d+)?)([kKmM]?)\\s*(.*)?$");

    // keyword (lowercase) → system category name
    private static final Map<String, String> KEYWORD_TO_CATEGORY = Map.ofEntries(
            Map.entry("grab", "Transport"),
            Map.entry("taxi", "Transport"),
            Map.entry("xe", "Transport"),
            Map.entry("bus", "Transport"),
            Map.entry("xăng", "Transport"),
            Map.entry("ăn", "Food & Dining"),
            Map.entry("bún", "Food & Dining"),
            Map.entry("phở", "Food & Dining"),
            Map.entry("cafe", "Food & Dining"),
            Map.entry("coffee", "Food & Dining"),
            Map.entry("trà", "Food & Dining"),
            Map.entry("com", "Food & Dining"),
            Map.entry("lunch", "Food & Dining"),
            Map.entry("dinner", "Food & Dining"),
            Map.entry("rent", "Housing"),
            Map.entry("thuê", "Housing"),
            Map.entry("nhà", "Housing"),
            Map.entry("điện", "Utilities"),
            Map.entry("nước", "Utilities"),
            Map.entry("internet", "Utilities"),
            Map.entry("phone", "Subscriptions"),
            Map.entry("netflix", "Subscriptions"),
            Map.entry("spotify", "Subscriptions"),
            Map.entry("gym", "Personal Care"),
            Map.entry("thuoc", "Healthcare"),
            Map.entry("bệnh viện", "Healthcare"),
            Map.entry("hospital", "Healthcare"),
            Map.entry("school", "Education"),
            Map.entry("học", "Education"),
            Map.entry("book", "Education"),
            Map.entry("salary", "Salary"),
            Map.entry("lương", "Salary"),
            Map.entry("freelance", "Freelance")
    );

    private final CategoryRepository categoryRepository;

    public ParseResponse parse(String input) {
        String trimmed = input.trim();
        Matcher matcher = AMOUNT_PATTERN.matcher(trimmed);

        if (!matcher.matches()) {
            return new ParseResponse(BigDecimal.ZERO, trimmed, null, null);
        }

        BigDecimal amount = parseAmount(matcher.group(1), matcher.group(2));
        String description = matcher.group(3) != null ? matcher.group(3).trim() : "";

        String categoryName = matchCategory(description);
        Optional<Category> category = categoryRepository.findByNameAndUserIsNull(categoryName);

        return new ParseResponse(
                amount,
                description,
                category.map(Category::getId).orElse(null),
                category.map(Category::getName).orElse(null)
        );
    }

    private BigDecimal parseAmount(String digits, String suffix) {
        // Normalize: replace comma decimal separator with dot
        String normalized = digits.replace(",", ".");
        BigDecimal base = new BigDecimal(normalized);

        return switch (suffix.toLowerCase()) {
            case "k" -> base.multiply(BigDecimal.valueOf(1_000));
            case "m" -> base.multiply(BigDecimal.valueOf(1_000_000));
            default -> base;
        };
    }

    private String matchCategory(String description) {
        if (description == null || description.isBlank()) {
            return "Other Expense";
        }
        String lower = description.toLowerCase();
        for (Map.Entry<String, String> entry : KEYWORD_TO_CATEGORY.entrySet()) {
            if (lower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "Other Expense";
    }
}
