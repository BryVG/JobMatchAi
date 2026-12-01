package com.jobmatch.api.jobmatch;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ResumeProfileExtractor {

    private static final List<RoleKeyword> ROLE_KEYWORDS = List.of(
            new RoleKeyword("Desenvolvedor Full Stack", List.of("desenvolvedor full stack", "full stack developer")),
            new RoleKeyword("Desenvolvedor Front-end", List.of("desenvolvedor front-end", "frontend developer", "front-end developer")),
            new RoleKeyword("Desenvolvedor Back-end", List.of("desenvolvedor back-end", "backend developer", "back-end developer")),
            new RoleKeyword("Engenheiro de Software", List.of("engenheiro de software", "software engineer")),
            new RoleKeyword("Analista de Dados", List.of("analista de dados", "data analyst")),
            new RoleKeyword("Cientista de Dados", List.of("cientista de dados", "data scientist")),
            new RoleKeyword("Engenheiro DevOps", List.of("engenheiro devops", "devops engineer")),
            new RoleKeyword("Engenheiro de QA", List.of("engenheiro de qa", "qa engineer", "quality assurance")),
            new RoleKeyword("Gerente de Produto", List.of("gerente de produto", "product manager")),
            new RoleKeyword("Designer UX", List.of("designer ux", "ux designer"))
    );

    private static final List<String> SKILL_KEYWORDS = List.of(
            "Java", "Spring Boot", "Spring", "React", "TypeScript", "JavaScript", "Node.js", "Python",
            "SQL", "PostgreSQL", "MySQL", "MongoDB", "AWS", "Azure", "GCP", "Docker", "Kubernetes",
            "Git", "REST", "GraphQL", "HTML", "CSS", "Angular", "Vue", "C#", ".NET", "C++", "Go",
            "Rust", "Django", "Flask", "FastAPI", "Kafka", "Redis", "Terraform", "Jenkins", "CI/CD",
            "Machine Learning", "Excel", "Power BI", "Tableau", "Figma"
    );

    private static final Pattern LOCATION = Pattern.compile(
            "(?im)^\\s*(?:localização|localidade|cidade|location)\\s*[:\\-]\\s*([^\\r\\n]+)"
    );
    private static final Pattern STATE_SUFFIX = Pattern.compile("(?i)^(.+?)(?:,\\s*([A-Z]{2}))?$");

    ProfileFields extract(String sourceText) {
        String safeText = PiiRedactor.redact(sourceText);
        String normalized = normalize(safeText);
        String targetRole = findRole(normalized);
        String seniority = findSeniority(normalized);
        List<String> skills = findSkills(normalized);
        String location = findLocation(safeText);
        String workMode = findWorkMode(normalized);
        return new ProfileFields(targetRole, seniority, skills, location, workMode);
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private String findRole(String text) {
        for (RoleKeyword role : ROLE_KEYWORDS) {
            if (role.keywords().stream().anyMatch(text::contains)) {
                return role.label();
            }
        }
        return null;
    }

    private String findSeniority(String text) {
        if (containsAny(text, "estágio", "estagiário", "estagiaria", "intern", "trainee", "junior", "júnior", "jr.")) {
            return "Júnior";
        }
        if (containsAny(text, "principal", "staff", "lead", "tech lead", "líder técnico", "lider tecnico")) {
            return "Lead/Principal";
        }
        if (containsAny(text, "senior", "sênior", "sr.")) {
            return "Sênior";
        }
        if (containsAny(text, "pleno", "mid-level", "mid level", "intermediate")) {
            return "Pleno";
        }
        return null;
    }

    private List<String> findSkills(String text) {
        Set<String> found = new LinkedHashSet<>();
        for (String skill : SKILL_KEYWORDS) {
            Pattern pattern = Pattern.compile(
                    "(?i)(?<![\\p{Alnum}])" + Pattern.quote(skill) + "(?![\\p{Alnum}])"
            );
            if (pattern.matcher(text).find()) {
                found.add(skill);
            }
        }
        return new ArrayList<>(found);
    }

    private String findLocation(String text) {
        Matcher matcher = LOCATION.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        String candidate = PiiRedactor.redactField(matcher.group(1));
        if (candidate == null || candidate.isBlank() || candidate.matches(".*\\d.*")) {
            return null;
        }
        Matcher cityState = STATE_SUFFIX.matcher(candidate);
        if (!cityState.matches()) {
            return null;
        }
        String city = cityState.group(1).trim();
        String state = cityState.group(2);
        String result = state == null ? city : city + ", " + state.toUpperCase(Locale.ROOT);
        return result.length() <= 120 ? result : null;
    }

    private String findWorkMode(String text) {
        if (containsAny(text, "remoto", "remote", "home office")) {
            return "REMOTO";
        }
        if (containsAny(text, "híbrido", "hibrido", "hybrid")) {
            return "HIBRIDO";
        }
        if (containsAny(text, "presencial", "on-site", "onsite", "office-based")) {
            return "PRESENCIAL";
        }
        return null;
    }

    private boolean containsAny(String text, String... values) {
        for (String value : values) {
            if (text.contains(value)) {
                return true;
            }
        }
        return false;
    }

    public record ProfileFields(
            String targetRole,
            String seniority,
            List<String> skills,
            String location,
            String workMode
    ) {
    }

    private record RoleKeyword(String label, List<String> keywords) {
    }
}
