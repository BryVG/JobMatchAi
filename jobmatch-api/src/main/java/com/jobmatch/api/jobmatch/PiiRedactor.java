package com.jobmatch.api.jobmatch;

import java.util.regex.Pattern;

final class PiiRedactor {

    private static final Pattern EMAIL = Pattern.compile(
            "(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b"
    );
    private static final Pattern CPF = Pattern.compile(
            "(?<!\\d)(?:\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}|\\d{11})(?!\\d)"
    );
    private static final Pattern PHONE = Pattern.compile(
            "(?<!\\d)(?:\\+?\\s*55\\s*)?(?:\\(?\\d{2}\\)?\\s*)?(?:9?\\d{4})[-.\\s]?\\d{4}(?!\\d)"
    );
    private static final Pattern ADDRESS_LINE = Pattern.compile(
            "(?i)^\\s*(?:endereço|address|rua|r\\.|avenida|av\\.?|logradouro|bairro|cep|postal\\s+code)\\b.*$"
    );
    private static final Pattern PERSONAL_SECTION = Pattern.compile(
            "(?i)^\\s*(?:dados pessoais|informações pessoais|personal information|contact details|contato)\\s*:?\\s*$"
    );
    private static final Pattern SECTION_HEADING = Pattern.compile(
            "(?i)^\\s*(?:resumo|summary|experiência|experiencia|experience|histórico profissional|"
                    + "historico profissional|professional experience|habilidades|skills|formação|formacao|education)\\s*:?\\s*$"
    );

    private PiiRedactor() {
    }

    static String redact(String text) {
        StringBuilder safeText = new StringBuilder();
        boolean skipPersonalSection = false;

        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (PERSONAL_SECTION.matcher(trimmed).matches()) {
                skipPersonalSection = true;
                continue;
            }
            if (skipPersonalSection && SECTION_HEADING.matcher(trimmed).matches()) {
                skipPersonalSection = false;
            }
            if (skipPersonalSection || ADDRESS_LINE.matcher(trimmed).matches()) {
                continue;
            }

            String redacted = EMAIL.matcher(line).replaceAll(" ");
            redacted = CPF.matcher(redacted).replaceAll(" ");
            redacted = PHONE.matcher(redacted).replaceAll(" ");
            safeText.append(redacted).append('\n');
        }

        return safeText.toString();
    }

    static String redactField(String value) {
        if (value == null) {
            return null;
        }
        String redacted = EMAIL.matcher(value).replaceAll("");
        redacted = CPF.matcher(redacted).replaceAll("");
        redacted = PHONE.matcher(redacted).replaceAll("");
        return redacted.replaceAll("\\s+", " ").trim();
    }
}
