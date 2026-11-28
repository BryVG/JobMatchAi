package com.jobmatch.api.job;

import com.jobmatch.api.source.JobSource;
import com.jobmatch.api.source.JobSourceRepository;
import com.jobmatch.api.source.JobSourceStatus;
import com.jobmatch.api.source.SourceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class JobServiceFilterTest {

    @Autowired
    private JobService jobService;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobSourceRepository jobSourceRepository;

    private void limparBanco() {
        jobRepository.deleteAll();
        jobSourceRepository.deleteAll();
    }

    private JobSource criarFonte(String nome, SourceType tipo, JobSourceStatus status) {
        JobSource fonte = new JobSource();
        fonte.setName(nome);
        fonte.setBaseUrl("https://" + nome.toLowerCase() + ".test.com");
        fonte.setSourceType(tipo);
        fonte.setStatus(status);
        return jobSourceRepository.save(fonte);
    }

    private void criarVaga(String title, String company, String location, WorkMode workMode, JobSource fonte) {
        Job vaga = new Job();
        vaga.setTitle(title);
        vaga.setCompany(company);
        vaga.setDescription("Descrição da vaga " + title);
        vaga.setLocation(location);
        vaga.setWorkMode(workMode);
        vaga.setApplicationUrl("https://example.com/apply");
        vaga.setSource(fonte);
        vaga.setExternalId("ext-" + UUID.randomUUID());
        jobRepository.save(vaga);
    }

    @Test
    void deveFiltrarPorTitleIsolado() {
        limparBanco();
        JobSource fonte = criarFonte("Fonte A", SourceType.JOB_BOARD, JobSourceStatus.ACTIVE);
        criarVaga("Estagiário de Java", "Empresa X", "São Paulo", WorkMode.REMOTE, fonte);
        criarVaga("Desenvolvedor Sênior", "Empresa Y", "Rio de Janeiro", WorkMode.HYBRID, fonte);
        criarVaga("Analista de Testes", "Empresa Z", "São Paulo", WorkMode.ONSITE, fonte);

        List<JobResponseDTO> resultado = jobService.listJobs("Estagiário", null, null, null);

        assertEquals(1, resultado.size());
        assertEquals("Estagiário de Java", resultado.get(0).getTitle());
    }

    @Test
    void deveFiltrarPorCompanyIsolado() {
        limparBanco();
        JobSource fonte = criarFonte("Fonte B", SourceType.COMPANY_SITE, JobSourceStatus.ACTIVE);
        criarVaga("Vaga A", "Empresa Alpha", "São Paulo", WorkMode.REMOTE, fonte);
        criarVaga("Vaga B", "Empresa Beta", "Rio de Janeiro", WorkMode.HYBRID, fonte);
        criarVaga("Vaga C", "Empresa Alpha", "Belo Horizonte", WorkMode.ONSITE, fonte);

        List<JobResponseDTO> resultado = jobService.listJobs(null, "Empresa Alpha", null, null);

        assertEquals(2, resultado.size());
        assertTrue(resultado.stream().allMatch(j -> j.getCompany().equals("Empresa Alpha")));
    }

    @Test
    void deveFiltrarPorLocationIsolado() {
        limparBanco();
        JobSource fonte = criarFonte("Fonte C", SourceType.AGGREGATOR, JobSourceStatus.ACTIVE);
        criarVaga("Vaga A", "Empresa A", "São Paulo", WorkMode.REMOTE, fonte);
        criarVaga("Vaga B", "Empresa B", "Rio de Janeiro", WorkMode.HYBRID, fonte);
        criarVaga("Vaga C", "Empresa C", "São Paulo", WorkMode.ONSITE, fonte);

        List<JobResponseDTO> resultado = jobService.listJobs(null, null, "São Paulo", null);

        assertEquals(2, resultado.size());
        assertTrue(resultado.stream().allMatch(j -> j.getLocation().equals("São Paulo")));
    }

    @Test
    void deveFiltrarPorWorkModeIsolado() {
        limparBanco();
        JobSource fonte = criarFonte("Fonte D", SourceType.JOB_BOARD, JobSourceStatus.ACTIVE);
        criarVaga("Vaga A", "Empresa A", "São Paulo", WorkMode.REMOTE, fonte);
        criarVaga("Vaga B", "Empresa B", "Rio de Janeiro", WorkMode.HYBRID, fonte);
        criarVaga("Vaga C", "Empresa C", "Belo Horizonte", WorkMode.ONSITE, fonte);

        List<JobResponseDTO> resultado = jobService.listJobs(null, null, null, WorkMode.HYBRID);

        assertEquals(1, resultado.size());
        assertEquals(WorkMode.HYBRID, resultado.get(0).getWorkMode());
    }

    @Test
    void deveFiltrarPorCombinacaoDeFiltros() {
        limparBanco();
        JobSource fonte = criarFonte("Fonte E", SourceType.OTHER, JobSourceStatus.ACTIVE);
        criarVaga("Desenvolvedor Java", "Empresa Tech", "São Paulo", WorkMode.REMOTE, fonte);
        criarVaga("Desenvolvedor Python", "Empresa Tech", "Rio de Janeiro", WorkMode.HYBRID, fonte);
        criarVaga("Desenvolvedor Java", "Outra Empresa", "São Paulo", WorkMode.ONSITE, fonte);

        List<JobResponseDTO> resultado = jobService.listJobs("Desenvolvedor Java", "Empresa Tech", "São Paulo", WorkMode.REMOTE);

        assertEquals(1, resultado.size());
        assertEquals("Desenvolvedor Java", resultado.get(0).getTitle());
        assertEquals("Empresa Tech", resultado.get(0).getCompany());
        assertEquals("São Paulo", resultado.get(0).getLocation());
        assertEquals(WorkMode.REMOTE, resultado.get(0).getWorkMode());
    }

    @Test
    void deveRetornarTodasQuandoNenhumFiltroInformado() {
        limparBanco();
        JobSource fonte = criarFonte("Fonte F", SourceType.JOB_BOARD, JobSourceStatus.ACTIVE);
        criarVaga("Vaga A", "Empresa A", "São Paulo", WorkMode.REMOTE, fonte);
        criarVaga("Vaga B", "Empresa B", "Rio de Janeiro", WorkMode.HYBRID, fonte);

        List<JobResponseDTO> resultado = jobService.listJobs(null, null, null, null);

        assertEquals(2, resultado.size());
    }
}