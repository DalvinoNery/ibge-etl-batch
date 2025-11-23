package com.example.springbatchtsecandidatos.service;

import com.example.springbatchtsecandidatos.util.CsvUtils;
import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Service
public class CsvDownloadService {

    @Value("file:D:/ProjetoTeste/consulta_cand_2024/consulta_cand_2024_PA.csv")
    private Resource candidatosFile;

    public File loadLocalFileToTemp() throws IOException {
        File temp = File.createTempFile("consulta_cand_2024", ".csv");
        FileUtils.copyFile(candidatosFile.getFile(), temp);
        return temp;
    }


    public List<String> readHeader(File file) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), "Cp1252"))) {

            String headerLine = br.readLine();
            return List.of(parseCsvLine(headerLine));
        }
    }

    private String[] parseCsvLine(String line) {
        try {
            CSVParser parser = CsvUtils.defaultParser();

            try (CSVReader reader = new CSVReaderBuilder(new StringReader(line))
                    .withCSVParser(parser)
                    .build()) {

                return reader.readNext();
            }

        } catch (Exception e) {
            throw new RuntimeException("Erro ao fazer parse da linha CSV: " + line, e);
        }
    }
}
