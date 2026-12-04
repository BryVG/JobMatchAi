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
    private static final Pattern PERSONAL_DATA_LINE = Pattern.compile(
            "(?i)^\\s*(?:nome(?: completo)?|full name|e-?mail|telefone|celular|phone|cpf|rg|"
                    + "data de nascimento|birth date|estado civil|marital status|nacionalidade|nationality)"
                    + "\\s*[:\\-].*$"
    );
    private static final Pattern PERSONAL_SECTION_HEADER = Pattern.compile(
            "(?i)^\\s*(?:dados pessoais|informações pessoais|personal information|contact details|contato)\\s*:?\\s*$"
    );
    private PiiRedactor() {
    }

    static String redact(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder safeText = new StringBuilder();
        for (String line : text.split("\\R")) {
            if (ADDRESS_LINE.matcher(line).matches()
                    || PERSONAL_DATA_LINE.matcher(line).matches()
                    || PERSONAL_SECTION_HEADER.matcher(line).matches()) {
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
