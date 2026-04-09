package com.financeassistant.bankimport.parser;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ParserRegistryTest {

    @Test
    void getParserByExactBankNameReturnsTpBankParser() {
        TpBankStatementParser tpParser = new TpBankStatementParser();
        ParserRegistry registry = new ParserRegistry(List.of(tpParser));

        Optional<StatementParser> result = registry.getParser("TPBank");

        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(TpBankStatementParser.class);
    }

    @Test
    void getParserCaseInsensitiveReturnsParser() {
        TpBankStatementParser tpParser = new TpBankStatementParser();
        ParserRegistry registry = new ParserRegistry(List.of(tpParser));

        Optional<StatementParser> result = registry.getParser("tpbank");

        assertThat(result).isPresent();
        assertThat(result.get()).isInstanceOf(TpBankStatementParser.class);
    }

    @Test
    void getParserForUnknownBankReturnsEmpty() {
        TpBankStatementParser tpParser = new TpBankStatementParser();
        ParserRegistry registry = new ParserRegistry(List.of(tpParser));

        Optional<StatementParser> result = registry.getParser("VCB");

        assertThat(result).isEmpty();
    }

    @Test
    void registryWithMultipleParsersMapsByBankName() {
        StatementParser vcbParser = mock(StatementParser.class);
        when(vcbParser.bankName()).thenReturn("VCB");

        StatementParser mbParser = mock(StatementParser.class);
        when(mbParser.bankName()).thenReturn("MBBank");

        TpBankStatementParser tpParser = new TpBankStatementParser();

        ParserRegistry registry = new ParserRegistry(List.of(tpParser, vcbParser, mbParser));

        assertThat(registry.getParser("TPBank")).isPresent();
        assertThat(registry.getParser("VCB")).isPresent();
        assertThat(registry.getParser("MBBank")).isPresent();
        assertThat(registry.getParser("Techcombank")).isEmpty();
    }
}
