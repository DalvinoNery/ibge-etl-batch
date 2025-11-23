package com.example.springbatchtsecandidatos.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.Chunk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class MapItemWriter {

    private static final Logger log = LoggerFactory.getLogger(MapItemWriter.class);
    private final JdbcTemplate jdbc;
    private final String tableName = "candidatos_tse";

    public MapItemWriter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void write(Chunk<? extends Map<String, Object>> chunk) {
        if (chunk == null || chunk.isEmpty()) return;

        List<? extends Map<String, Object>> items = chunk.getItems();

        Map<String, Object> first = items.get(0);
        List<String> columns = first.keySet().stream()
                .map(String::toLowerCase)
                .toList();

        String cols = columns.stream()
                .map(c -> "\"" + c + "\"")
                .collect(Collectors.joining(", "));

        String params = columns.stream()
                .map(c -> "?")
                .collect(Collectors.joining(", "));

        String sql = String.format("INSERT INTO %s (%s) VALUES (%s)",
                tableName, cols, params);

        for (Map<String, Object> row : items) {
            Object[] vals = columns.stream()
                    .map(col -> normalizeValue(getValue(row, col), col))
                    .toArray();
            try {
                jdbc.update(sql, vals);
            } catch (Exception e) {
                log.error("ERRO AO INSERIR: " + e.getMessage());
                throw e;
            }
        }
        log.info(">>> {} registros inseridos na tabela {}", items.size(), tableName);
    }

    private Object getValue(Map<String, Object> row, String col) {
        if (row.containsKey(col)) return row.get(col);
        String up = col.toUpperCase();
        if (row.containsKey(up)) return row.get(up);
        String low = col.toLowerCase();
        if (row.containsKey(low)) return row.get(low);
        return null;
    }

    private Object normalizeValue(Object v, String columnName) {
        if (v == null) return null;

        // mantém datas e horas já convertidas
        if (v instanceof LocalDate date) return java.sql.Date.valueOf(date);
        if (v instanceof LocalTime time) return Time.valueOf(time);
        if (v instanceof LocalDateTime dt) return java.sql.Timestamp.valueOf(dt);

        String cleaned = v.toString().trim();
        if (cleaned.isEmpty()) return null;

        String col = columnName.toLowerCase();

        // --- valores negativos devem virar NULL (exceto CPF/Título) ---
        if (cleaned.matches("-\\d+(\\.\\d+)?")) {
            return null;
        }

        // --- CPF sempre texto (mesmo se vier negativo no CSV) ---
        if (col.startsWith("nr_cpf")) {
            return cleaned;
        }

        // --- título eleitoral sempre texto ---
        if (col.startsWith("nr_titulo")) {
            return cleaned;
        }

        // --- quando o número tem mais de 9 dígitos: manter como texto ---
        if (cleaned.matches("\\d+") && cleaned.length() > 9) {
            return cleaned;
        }

        // --- TIME: HH:mm:ss ---
        if (cleaned.matches("\\d{2}:\\d{2}:\\d{2}")) {
            return convertTime(cleaned);
        }

        // --- DATE: dd/MM/yyyy ---
        if (cleaned.matches("\\d{2}/\\d{2}/\\d{4}")) {
            return convertDate(cleaned);
        }

        // --- DATETIME: dd/MM/yyyy HH:mm:ss ---
        if (cleaned.matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}")) {
            return convertDateTime(cleaned);
        }

        // --- inteiro ---
        if (cleaned.matches("\\d+")) {
            try {
                return Integer.parseInt(cleaned);
            } catch (Exception e) {
                return Long.parseLong(cleaned);
            }
        }

        // --- decimal ---
        if (cleaned.matches("\\d+\\.\\d+")) {
            return Double.parseDouble(cleaned);
        }

        // mantém como texto
        return cleaned;
    }





    private java.sql.Date convertDate(String v) {
        try {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            LocalDate d = LocalDate.parse(v, f);
            return java.sql.Date.valueOf(d);
        } catch (Exception e) {
            return null;
        }
    }

    private Time convertTime(String v) {
        try {
            LocalTime t = LocalTime.parse(v);
            return Time.valueOf(t);
        } catch (Exception e) {
            return null;
        }
    }

    private java.sql.Timestamp convertDateTime(String v) {
        try {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
            LocalDateTime dt = LocalDateTime.parse(v, f);
            return java.sql.Timestamp.valueOf(dt);
        } catch (Exception e) {
            return null;
        }
    }
}
