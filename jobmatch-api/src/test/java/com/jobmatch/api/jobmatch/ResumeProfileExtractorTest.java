package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResumeProfileExtractorTest {

    private final ResumeProfileExtractor extractor = new ResumeProfileExtractor();

    @Test
    void extractsOnlyProfessionalFieldsAndRedactsContactDetails() {
        String text = """
                Ana Silva
                ana.silva@example.com
                CPF: 123.456.789-09
                Analista de Dados Pleno
                Habilidades: Python, SQL, PostgreSQL
                Localização: São Paulo, SP
                Trabalho remoto
                """;

        ResumeProfileExtractor.ProfileFields profile = extractor.extract(text);

        assertEquals("Analista de Dados", profile.targetRole());
        assertEquals("Pleno", profile.seniority());
        assertEquals("São Paulo, SP", profile.location());
        assertEquals("REMOTO", profile.workMode());
        assertTrue(profile.skills().contains("Python"));
        assertTrue(profile.skills().contains("SQL"));
        assertTrue(profile.skills().contains("PostgreSQL"));
        assertTrue(profile.skills().stream().noneMatch(skill -> skill.contains("@") || skill.contains("Ana")));
    }

    @Test
    void leavesUnknownFieldsUnavailableInsteadOfGuessing() {
        ResumeProfileExtractor.ProfileFields profile = extractor.extract("Experiência profissional em projetos diversos.");

        assertEquals(null, profile.targetRole());
        assertEquals(null, profile.seniority());
        assertTrue(profile.skills().isEmpty());
        assertEquals(null, profile.location());
        assertEquals(null, profile.workMode());
    }
}
