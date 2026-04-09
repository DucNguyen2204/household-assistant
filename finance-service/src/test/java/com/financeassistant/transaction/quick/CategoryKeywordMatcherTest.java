package com.financeassistant.transaction.quick;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.financeassistant.category.Category;
import com.financeassistant.category.CategoryRepository;
import com.financeassistant.category.CategoryType;
import com.financeassistant.transaction.dto.ParseResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryKeywordMatcherTest {

    @Mock CategoryRepository categoryRepository;
    @InjectMocks CategoryKeywordMatcher matcher;

    private Category category(String name) {
        return Category.builder().id(UUID.randomUUID()).name(name).type(CategoryType.EXPENSE).system(true).build();
    }

    @Test
    void parse_35kGrab_returnsTranportCategory() {
        when(categoryRepository.findByNameAndUserIsNull("Transport"))
                .thenReturn(Optional.of(category("Transport")));

        ParseResponse result = matcher.parse("35k grab");

        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.valueOf(35_000));
        assertThat(result.description()).isEqualTo("grab");
        assertThat(result.suggestedCategoryName()).isEqualTo("Transport");
        assertThat(result.suggestedCategoryId()).isNotNull();
    }

    @Test
    void parse_2point5mRent_returnsHousingCategory() {
        when(categoryRepository.findByNameAndUserIsNull("Housing"))
                .thenReturn(Optional.of(category("Housing")));

        ParseResponse result = matcher.parse("2.5m rent");

        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.valueOf(2_500_000));
        assertThat(result.description()).isEqualTo("rent");
        assertThat(result.suggestedCategoryName()).isEqualTo("Housing");
    }

    @Test
    void parse_unknownKeyword_returnsOtherExpense() {
        when(categoryRepository.findByNameAndUserIsNull("Other Expense"))
                .thenReturn(Optional.of(category("Other Expense")));

        ParseResponse result = matcher.parse("100k xyz");

        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.valueOf(100_000));
        assertThat(result.description()).isEqualTo("xyz");
        assertThat(result.suggestedCategoryName()).isEqualTo("Other Expense");
    }

    @Test
    void parse_capitalSuffix_parsesCorrectly() {
        when(categoryRepository.findByNameAndUserIsNull(anyString()))
                .thenReturn(Optional.empty());

        ParseResponse result = matcher.parse("50K coffee");

        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.valueOf(50_000));
        assertThat(result.description()).isEqualTo("coffee");
    }

    @Test
    void parse_noSuffix_parsesRawAmount() {
        when(categoryRepository.findByNameAndUserIsNull(anyString()))
                .thenReturn(Optional.empty());

        ParseResponse result = matcher.parse("500000 lunch");

        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.valueOf(500_000));
    }

    @Test
    void parse_invalidInput_returnsZeroAmount() {
        ParseResponse result = matcher.parse("not a number");

        assertThat(result.amount()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
