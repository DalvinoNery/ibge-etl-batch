package com.example.springbatchtsecandidatos.config;

import com.example.springbatchtsecandidatos.batch.MapFieldSetMapper;
import com.example.springbatchtsecandidatos.batch.MapItemWriter;
import com.example.springbatchtsecandidatos.service.CsvDownloadService;
import com.example.springbatchtsecandidatos.service.DynamicTableService;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.File;
import java.util.List;
import java.util.Map;

@Configuration
@EnableBatchProcessing
public class BatchConfig {

    @Autowired
    private CsvDownloadService csvDownloadService;

    @Autowired
    private DynamicTableService dynamicTableService;

    @Autowired
    private MapItemWriter mapItemWriter;

    @Bean
    public Job importJob(JobRepository jobRepository, Step importStep) {
        return new JobBuilder("importCandidatosJob", jobRepository)
                .start(importStep)
                .build();
    }

    @Bean
    public Step importStep(JobRepository jobRepository,
                           PlatformTransactionManager transactionManager) throws Exception {

        File csv = csvDownloadService.loadLocalFileToTemp();

        List<String> header = csvDownloadService.readHeader(csv);

        dynamicTableService.createTableIfNotExists(header, csv);

        // READER agora é Map<String, Object>
        FlatFileItemReader<Map<String, Object>> reader = new FlatFileItemReader<>();
        reader.setEncoding("ISO-8859-1");
        reader.setResource(new FileSystemResource(csv));
        reader.setLinesToSkip(1);

        FlexibleTokenizer tokenizer =
                new FlexibleTokenizer(header.toArray(new String[0]));

        DefaultLineMapper<Map<String, Object>> lineMapper = new DefaultLineMapper<>();
        lineMapper.setLineTokenizer(tokenizer);
        lineMapper.setFieldSetMapper(new MapFieldSetMapper(header.toArray(new String[0])));

        reader.setLineMapper(lineMapper);
        reader.afterPropertiesSet();

        ItemProcessor<Map<String,Object>, Map<String,Object>> processor = item -> item;


        // STEP também troca para Map<String, Object>
        return new StepBuilder("importCandidatosStep", jobRepository)
                .allowStartIfComplete(true)
                .<Map<String, Object>, Map<String, Object>>chunk(500, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(mapItemWriter::write)
                .build();
    }




}
