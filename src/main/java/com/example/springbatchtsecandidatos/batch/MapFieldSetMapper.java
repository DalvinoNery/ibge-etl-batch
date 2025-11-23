package com.example.springbatchtsecandidatos.batch;

import org.springframework.batch.item.file.transform.FieldSet;
import org.springframework.batch.item.file.mapping.FieldSetMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;


public class MapFieldSetMapper implements FieldSetMapper<Map<String, Object>> {

    private final String[] names;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public MapFieldSetMapper(String[] names) {
        this.names = names;
    }

    @Override
    public Map<String, Object> mapFieldSet(FieldSet fieldSet) {

        Map<String, Object> map = new LinkedHashMap<>();

        for (String name : names) {

            String raw = fieldSet.readString(name);

            if (raw == null) {
                map.put(name, null);
                continue;
            }

            raw = raw.trim();

            // Trata valores nulos do TSE
            if (raw.equalsIgnoreCase("#NULO") ||
                    raw.equalsIgnoreCase("#NE") ||
                    raw.equalsIgnoreCase("NULO") ||
                    raw.equalsIgnoreCase("null") ||
                    raw.equalsIgnoreCase("\"#NULO\"")) {

                map.put(name, null);
                continue;
            }

            // ===== TRATA DATA =====
            if (raw.matches("\\d{2}/\\d{2}/\\d{4}")) {
                try {
                    LocalDate date = LocalDate.parse(raw, DATE_FMT);
                    map.put(name, date);
                    continue;
                } catch (Exception ignored) {
                }
            }

            // ===== TRATA HORA =====
            if (raw.matches("\\d{2}:\\d{2}:\\d{2}")) {
                try {
                    LocalTime time = LocalTime.parse(raw, TIME_FMT);
                    map.put(name, time);
                    continue;
                } catch (Exception ignored) {
                }
            }

            // ===== TRATA NÚMEROS NEGATIVOS =====
            if (raw.matches("-?\\d+")) {
                try {
                    map.put(name, Long.parseLong(raw));
                    continue;
                } catch (Exception ignored) {
                }
            }

            // ===== SENÃO É STRING =====
            map.put(name, raw);
        }

        return map;
    }
}


