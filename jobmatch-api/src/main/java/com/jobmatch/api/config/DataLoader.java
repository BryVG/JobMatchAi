package com.jobmatch.api.config;

import com.jobmatch.api.source.JobSource;
import com.jobmatch.api.source.JobSourceRepository;
import com.jobmatch.api.source.JobSourceStatus;
import com.jobmatch.api.source.SourceType;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Profile("local")
public class DataLoader implements CommandLineRunner {

    private final JobSourceRepository jobSourceRepository;

    public DataLoader(JobSourceRepository jobSourceRepository) {
        this.jobSourceRepository = jobSourceRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (jobSourceRepository.count() > 0) {
            return;
        }

        JobSource linkedin = new JobSource();
        linkedin.setName("LinkedIn");
        linkedin.setBaseUrl("https://www.linkedin.com/jobs");
        linkedin.setSourceType(SourceType.JOB_BOARD);
        linkedin.setStatus(JobSourceStatus.ACTIVE);
        jobSourceRepository.save(linkedin);

        JobSource indeed = new JobSource();
        indeed.setName("Indeed");
        indeed.setBaseUrl("https://br.indeed.com");
        indeed.setSourceType(SourceType.JOB_BOARD);
        indeed.setStatus(JobSourceStatus.ACTIVE);
        jobSourceRepository.save(indeed);

        JobSource gupy = new JobSource();
        gupy.setName("Gupy");
        gupy.setBaseUrl("https://gupy.io");
        gupy.setSourceType(SourceType.COMPANY_SITE);
        gupy.setStatus(JobSourceStatus.ACTIVE);
        jobSourceRepository.save(gupy);

        JobSource catho = new JobSource();
        catho.setName("Catho");
        catho.setBaseUrl("https://www.catho.com.br");
        catho.setSourceType(SourceType.JOB_BOARD);
        catho.setStatus(JobSourceStatus.ACTIVE);
        jobSourceRepository.save(catho);

        JobSource vagas = new JobSource();
        vagas.setName("Vagas.com");
        vagas.setBaseUrl("https://www.vagas.com.br");
        vagas.setSourceType(SourceType.JOB_BOARD);
        vagas.setStatus(JobSourceStatus.ACTIVE);
        jobSourceRepository.save(vagas);

        JobSource glassdoor = new JobSource();
        glassdoor.setName("Glassdoor");
        glassdoor.setBaseUrl("https://www.glassdoor.com.br");
        glassdoor.setSourceType(SourceType.AGGREGATOR);
        glassdoor.setStatus(JobSourceStatus.ACTIVE);
        jobSourceRepository.save(glassdoor);

        System.out.println("Seed de fontes concluído: " + jobSourceRepository.count() + " fontes cadastradas.");
    }
}