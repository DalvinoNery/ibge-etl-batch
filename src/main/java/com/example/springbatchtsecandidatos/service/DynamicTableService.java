package com.example.springbatchtsecandidatos.service;

import com.example.springbatchtsecandidatos.util.CsvUtils;
import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.*;

@Service
public class DynamicTableService {

    private final JdbcTemplate jdbc;

    public DynamicTableService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Cria tabela dinamicamente com tipos corretos.
     */
    public void createTableIfNotExists(List<String> header, File csvFile) throws IOException {

        // 1. Ler primeira linha de dados
        String firstDataLine = getFirstDataLine(csvFile);
        if (firstDataLine == null) {
            throw new RuntimeException("Arquivo não possui linha de dados");
        }

        // 2. Separar tokens
        String[] tokens = splitCsvLine(firstDataLine);

        if (tokens.length != header.size()) {
            throw new RuntimeException("Header tem " + header.size() +
                    " colunas, mas linha de dados tem " + tokens.length);
        }

        // 3. Inferir tipos (com header limpo)
        Map<String, String> columnTypes = inferColumnTypes(header, tokens);

        // 4. Criar tabela dinamicamente
        createTable(columnTypes);
    }

    /**
     * Pega a primeira linha de dados.
     */
    private String getFirstDataLine(File file) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "Cp1252"))) {

            br.readLine(); // header
            return br.readLine(); // primeira linha de dados
        }
    }

    /**
     * Divide a linha por ; respeitando aspas.
     */
    private String[] splitCsvLine(String line) {
        try {
            CSVParser parser = CsvUtils.defaultParser();

            CSVReader reader = new CSVReaderBuilder(new StringReader(line))
                    .withCSVParser(parser)
                    .build();

            return reader.readNext();
        } catch (Exception e) {
            throw new RuntimeException("Erro ao fazer parse da linha CSV: " + line, e);
        }
    }

    /**
     * Remove aspas do header antes de usar como nome da coluna.
     */
    public String cleanHeaderName(String name) {
        if (name == null) return "";
        return name.trim()
                .replace("\"", "")   // remove aspas
                .replaceAll("\\s+", "_") // troca espaços por _
                .toLowerCase(); // padroniza
    }

    /**
     * Inferência de tipo por coluna.
     * Coluna nr_cpf_candidato sempre VARCHAR(20)
     */
    private Map<String, String> inferColumnTypes(List<String> header, String[] tokens) {
        Map<String, String> types = new LinkedHashMap<>();

        for (int i = 0; i < header.size(); i++) {

            String name = header.get(i).trim().replace("\"", "").toLowerCase();  // remove aspas do header
            String raw = tokens[i];

            // remover aspas dos valores
            String cleaned = raw == null ? "" : raw.trim().replaceAll("^\"|\"$", "");

            // Regra especial: CPF sempre VARCHAR(20)
            if (name.equalsIgnoreCase("nr_cpf_candidato")) {
                types.put(name, "VARCHAR(20)");
            } else {
                types.put(name, detectType(cleaned, name)); // detecta tipo correto
            }
        }

        return types;
    }

    private String detectType(String value, String columnName) {

        if (value == null || value.isEmpty() || value.equals("#NULO") || value.equals("#NE"))
            return "TEXT";

        String col = columnName.toLowerCase();

        // --- CPF ou Titulo sempre TEXT ---
        if (col.startsWith("nr_cpf") || col.startsWith("nr_titulo")|| col.startsWith("sq_")) {
            return "TEXT";
        }

        // --- inteiros pequenos ---
        if (value.matches("-?\\d+") && value.length() <= 9) {
            return "INTEGER";
        }

        // --- inteiros grandes ---
        if (value.matches("-?\\d+")) {
            return "BIGINT";
        }

        // --- decimais ---
        if (value.matches("-?\\d+\\.\\d+")) {
            return "NUMERIC";
        }

        // --- datas e horários ---
        if (value.matches("\\d{2}/\\d{2}/\\d{4}")) return "DATE";
        if (value.matches("\\d{2}:\\d{2}:\\d{2}")) return "TIME";
        if (value.matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}")) return "TIMESTAMP";

        return "TEXT";
    }

    /**
     * Monta o CREATE TABLE com tipos corretos.
     */
    private void createTable(Map<String, String> columns) {

        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE IF NOT EXISTS candidatos_tse (\n");

        List<String> defs = new ArrayList<>();

        // adiciona chave primaria
        defs.add("    id SERIAL PRIMARY KEY");

        // adiciona as demais colunas (todas NULLABLE)
        for (Map.Entry<String, String> e : columns.entrySet()) {
            defs.add("    \"" + e.getKey() + "\" " + e.getValue() + " NULL");
        }

        sb.append(String.join(",\n", defs));
        sb.append("\n);");

        jdbc.execute(sb.toString());
    }

}
