package com.example.springbatchtsecandidatos.config;

import org.springframework.batch.item.file.transform.AbstractLineTokenizer;

import java.util.ArrayList;
import java.util.List;

public class FlexibleTokenizer extends AbstractLineTokenizer {

    public FlexibleTokenizer(String[] names) {
        setNames(names); // obrigatório no Spring Batch 5
    }

    @Override
    protected List<String> doTokenize(String line) {

        String[] tokens = line.split(";", -1);
        List<String> cleaned = new ArrayList<>(tokens.length);

        for (String token : tokens) {

            if (token != null) {
                token = token.trim();

                // remove aspas externas
                if (token.startsWith("\"") && token.endsWith("\"") && token.length() > 1) {
                    token = token.substring(1, token.length() - 1);
                }

                // "#NULO" → null
                if (token.equalsIgnoreCase("#NULO")) {
                    token = null;
                }

                // "" → null
                if (token != null && token.isEmpty()) {
                    token = null;
                }
            }

            cleaned.add(token);
        }

        return cleaned;
    }
}
