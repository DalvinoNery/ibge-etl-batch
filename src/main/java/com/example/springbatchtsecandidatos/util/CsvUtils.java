package com.example.springbatchtsecandidatos.util;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;

public class CsvUtils {
    public static CSVParser defaultParser() {
        return new CSVParserBuilder()
                .withSeparator(';')
                .withQuoteChar('"')
                .withIgnoreQuotations(false)
                .build();
    }
}
