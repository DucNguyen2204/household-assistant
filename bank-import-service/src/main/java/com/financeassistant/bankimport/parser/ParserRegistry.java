package com.financeassistant.bankimport.parser;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ParserRegistry {

    private final Map<String, StatementParser> parsers;

    public ParserRegistry(List<StatementParser> parserList) {
        this.parsers = parserList.stream()
                .collect(Collectors.toMap(
                        p -> p.bankName().toLowerCase(),
                        Function.identity()));
    }

    public Optional<StatementParser> getParser(String bankName) {
        return Optional.ofNullable(parsers.get(bankName.toLowerCase()));
    }
}
