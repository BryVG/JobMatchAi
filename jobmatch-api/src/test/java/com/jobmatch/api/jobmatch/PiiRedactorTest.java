package com.jobmatch.api.jobmatch;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiiRedactorTest {

    @Test
    void removesContactDetailsWithoutDiscardingProfessionalSections() {
        String text = """
                Dados pessoais:
                Nome: Ana Silva
                E-mail: ana@example.com
                Telefone: 11987654321
                Endereço: Rua Exemplo, 123
                Experiência profissional
                Auditoria de demonstrações financeiras.
                Formação em Ciências Contábeis.
                Contato com fornecedores e clientes.
                """;

        String redacted = PiiRedactor.redact(text);

        assertFalse(redacted.contains("Ana Silva"));
        assertFalse(redacted.contains("ana@example.com"));
        assertFalse(redacted.contains("11987654321"));
        assertFalse(redacted.contains("Rua Exemplo"));
        assertTrue(redacted.contains("Auditoria de demonstrações financeiras."));
        assertTrue(redacted.contains("Formação em Ciências Contábeis."));
        assertTrue(redacted.contains("Contato com fornecedores e clientes."));
    }
}
