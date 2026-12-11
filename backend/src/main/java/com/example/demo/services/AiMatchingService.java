package com.example.demo.services;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.dtos.ResumeMatchResult;
import com.example.demo.models.Application;
import com.example.demo.models.Job;
import com.example.demo.models.Skill;
import com.example.demo.repositories.IApplicationRepository;
import com.example.demo.repositories.IJobRepository;
import com.example.demo.repositories.ISkillRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AiMatchingService {

    private static final Logger log = LoggerFactory.getLogger(AiMatchingService.class);

    private static final List<String> SKILL_TAXONOMY = Arrays.asList(
            "java", "spring", "spring boot", "spring security", "hibernate", "jpa",
            "angular", "typescript", "javascript", "react", "vue", "node.js", "nodejs",
            "html", "css", "less", "sass", "tailwind", "rxjs",
            "python", "django", "flask", "c#", ".net", "php", "laravel",
            "mysql", "postgresql", "mongodb", "redis", "sql", "nosql",
            "docker", "kubernetes", "ci/cd", "jenkins", "github actions", "terraform",
            "aws", "azure", "gcp", "cloud", "linux", "nginx",
            "git", "rest", "restful", "graphql", "microservices", "jwt", "oauth2",
            "figma", "ui/ux", "photoshop", "illustrator", "graphic design",
            "seo", "digital marketing", "analytics", "agile", "scrum", "jira",
            "machine learning", "ai", "nlp", "data science", "pandas"
    );

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
            "will", "have", "has", "had", "our", "your", "you", "their", "about",
            "seeking", "looking", "role", "job", "work", "team", "experience", "years",
            "build", "using", "into", "over", "more", "than", "such", "able", "strong"
    );

    @Autowired
    private IApplicationRepository applicationRep;

    @Autowired
    private IJobRepository jobRep;

    @Autowired
    private ISkillRepository skillRep;

    @Autowired
    private ApplicationService applicationService;

    @Value("${application.ai.gemini-api-key:}")
    private String geminiApiKey;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ResumeMatchResult matchApplication(Long applicationId) throws IOException {
        Application application = applicationRep.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found with id: " + applicationId));

        Job job = application.getJob();
        if (job == null) {
            throw new IllegalArgumentException("Job not associated with this application.");
        }

        byte[] pdfBytes = applicationService.getCV(applicationId);
        String cvText = extractPdfText(pdfBytes);

        byte[] coverLetterBytes = applicationService.getCoverLetter(applicationId);
        String coverLetterText = extractPdfText(coverLetterBytes);

        StringBuilder candidateProfile = new StringBuilder(cvText);
        if (!coverLetterText.isBlank()) {
            candidateProfile.append("\nCover Letter PDF:\n").append(coverLetterText);
        }
        if (application.getDescription() != null) {
            candidateProfile.append("\nCover Letter Note: ").append(application.getDescription());
        }
        if (application.getCandidate() != null) {
            List<Skill> skills = skillRep.findByCandidateId(application.getCandidate().getId());
            if (!skills.isEmpty()) {
                String skillNames = skills.stream().map(Skill::getName).collect(Collectors.joining(", "));
                candidateProfile.append("\nRegistered Skills: ").append(skillNames);
            }
        }

        return evaluateMatch(job, candidateProfile.toString(), cvText);
    }

    public ResumeMatchResult matchUploadedCvToJob(Long jobId, MultipartFile cvFile, String coverLetter) throws IOException {
        if (cvFile == null || cvFile.isEmpty()) {
            throw new IllegalArgumentException("Please upload a PDF file to analyze.");
        }
        Job job = jobRep.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found with id: " + jobId));

        String cvText = extractPdfText(cvFile.getBytes());
        StringBuilder candidateText = new StringBuilder(cvText);
        if (coverLetter != null && !coverLetter.isBlank()) {
            candidateText.append("\nCover Letter: ").append(coverLetter);
        }

        return evaluateMatch(job, candidateText.toString(), cvText);
    }

    public static String extractPdfText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return "";
        }
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            log.warn("Could not extract PDF text: {}", e.getMessage());
            return "";
        }
    }

    private ResumeMatchResult evaluateMatch(Job job, String candidateText, String rawCvText) {
        String email = extractEmail(rawCvText);
        String phone = extractPhone(rawCvText);

        ResumeMatchResult result;
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            try {
                result = callGeminiAi(job, candidateText);
                result.setExtractedEmail(email);
                result.setExtractedPhone(phone);
                return result;
            } catch (Exception e) {
                log.warn("Gemini AI call failed, falling back to built-in NLP engine: {}", e.getMessage());
            }
        }
        result = runLocalNlpMatcher(job, candidateText);
        result.setExtractedEmail(email);
        result.setExtractedPhone(phone);
        return result;
    }

    public static String extractName(String text) {
        if (text == null || text.isBlank()) return null;
        String[] lines = text.split("\\r?\\n");
        int checked = 0;
        for (String rawLine : lines) {
            String line = rawLine.trim().replaceAll("\\s+", " ");
            if (line.isEmpty()) continue;
            checked++;
            if (checked > 12) break;

            String lower = line.toLowerCase(Locale.ROOT);
            if (line.contains("@") || line.matches(".*\\d.*") || lower.contains("http") || lower.contains("linkedin") || lower.contains("github")) {
                continue;
            }
            if (lower.equals("resume") || lower.equals("cv") || lower.equals("curriculum vitae")
                    || lower.contains("profile") || lower.contains("summary") || lower.contains("contact")
                    || lower.contains("experience") || lower.contains("education") || lower.contains("skills")) {
                continue;
            }
            String[] words = line.split(" ");
            if (words.length >= 2 && words.length <= 4 && line.matches("^[\\p{L} .'-]+$") && line.length() <= 45) {
                return line;
            }
        }
        return null;
    }

    public static String extractEmail(String text) {
        if (text == null || text.isBlank()) return null;
        Pattern p = Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");
        Matcher m = p.matcher(text);
        return m.find() ? m.group() : null;
    }

    public static String extractPhone(String text) {
        if (text == null || text.isBlank()) return null;
        Pattern p = Pattern.compile("(?:\\+?\\d{1,3}[\\s.\\-]?)?(?:\\(?\\d{2,4}\\)?[\\s.\\-]?)?\\d{2,4}[\\s.\\-]?\\d{2,4}[\\s.\\-]?\\d{2,4}");
        Matcher m = p.matcher(text);
        while (m.find()) {
            String candidate = m.group().trim();
            String digitsOnly = candidate.replaceAll("\\D", "");
            if (digitsOnly.length() >= 8 && digitsOnly.length() <= 15) {
                return candidate;
            }
        }
        return null;
    }

    private ResumeMatchResult callGeminiAi(Job job, String candidateText) throws Exception {
        String truncatedCv = candidateText.length() > 6000 ? candidateText.substring(0, 6000) : candidateText;
        String prompt = String.format(
                "You are an expert technical recruiter AI. Compare the candidate resume/profile to the job posting.\n" +
                "Job Title: %s\nCompany: %s\nContract: %s\nJob Description: %s\n\nCandidate Resume & Profile:\n%s\n\n" +
                "Return ONLY valid JSON (no markdown) with fields: " +
                "{\"score\": <integer 0-100>, \"matchedSkills\": [<up to 8 strings>], \"missingSkills\": [<up to 6 strings>], \"summary\": \"<2 concise sentences>\"}",
                job.getTitle(), job.getCompany(), job.getType(), job.getDescription(), truncatedCv
        );

        Map<String, Object> bodyMap = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );
        String requestJson = objectMapper.writeValueAsString(bodyMap);

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + geminiApiKey))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(20))
                .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("Gemini API returned status " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
        text = text.replaceAll("```json", "").replaceAll("```", "").trim();

        JsonNode resultNode = objectMapper.readTree(text);
        int score = Math.max(0, Math.min(100, resultNode.path("score").asInt(50)));

        List<String> matched = new ArrayList<>();
        resultNode.path("matchedSkills").forEach(n -> matched.add(n.asText()));
        List<String> missing = new ArrayList<>();
        resultNode.path("missingSkills").forEach(n -> missing.add(n.asText()));
        String summary = resultNode.path("summary").asText("AI evaluation completed.");

        return ResumeMatchResult.builder()
                .score(score)
                .matchLevel(resolveMatchLevel(score))
                .matchedSkills(matched)
                .missingSkills(missing)
                .summary(summary)
                .engine("Gemini 1.5 Flash AI")
                .build();
    }

    private ResumeMatchResult runLocalNlpMatcher(Job job, String candidateText) {
        String jobText = (safe(job.getTitle()) + " " + safe(job.getDescription()) + " " + safe(job.getType())).toLowerCase(Locale.ROOT);
        String candLower = safe(candidateText).toLowerCase(Locale.ROOT);

        Set<String> jobSkills = extractSkills(jobText);
        Set<String> candSkills = extractSkills(candLower);

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();

        for (String reqSkill : jobSkills) {
            if (candSkills.contains(reqSkill) || candLower.contains(reqSkill)) {
                matchedSkills.add(formatSkill(reqSkill));
            } else {
                missingSkills.add(formatSkill(reqSkill));
            }
        }

        // Also include extra candidate skills found if job taxonomy was small
        if (matchedSkills.isEmpty()) {
            for (String cs : candSkills) {
                if (matchedSkills.size() < 5) {
                    matchedSkills.add(formatSkill(cs));
                }
            }
        }

        double skillScore = jobSkills.isEmpty() ? 0.65 : (double) matchedSkills.size() / jobSkills.size();
        double cosineScore = computeCosineSimilarity(tokenize(jobText), tokenize(candLower));

        int finalScore = (int) Math.round((skillScore * 0.65 + Math.min(1.0, cosineScore * 1.6) * 0.35) * 100);
        if (candLower.isBlank()) {
            finalScore = 0;
        } else {
            finalScore = Math.max(15, Math.min(98, finalScore));
        }

        String level = resolveMatchLevel(finalScore);
        String summary = buildSummary(finalScore, job.getTitle(), matchedSkills, missingSkills);

        return ResumeMatchResult.builder()
                .score(finalScore)
                .matchLevel(level)
                .matchedSkills(matchedSkills)
                .missingSkills(missingSkills)
                .summary(summary)
                .engine("RecruiterHub NLP Engine")
                .build();
    }

    private Set<String> extractSkills(String text) {
        Set<String> found = new LinkedHashSet<>();
        for (String skill : SKILL_TAXONOMY) {
            String escaped = Pattern.quote(skill);
            Pattern p = Pattern.compile("(?<![a-z0-9])" + escaped + "(?![a-z0-9])");
            Matcher m = p.matcher(text);
            if (m.find()) {
                found.add(skill);
            }
        }
        return found;
    }

    private Map<String, Integer> tokenize(String text) {
        Map<String, Integer> freq = new HashMap<>();
        String[] tokens = text.replaceAll("[^a-z0-9+.# ]", " ").split("\\s+");
        for (String token : tokens) {
            if (token.length() >= 3 && !STOP_WORDS.contains(token)) {
                freq.put(token, freq.getOrDefault(token, 0) + 1);
            }
        }
        return freq;
    }

    private double computeCosineSimilarity(Map<String, Integer> v1, Map<String, Integer> v2) {
        if (v1.isEmpty() || v2.isEmpty()) {
            return 0.0;
        }
        double dot = 0.0;
        for (Map.Entry<String, Integer> e : v1.entrySet()) {
            if (v2.containsKey(e.getKey())) {
                dot += e.getValue() * v2.get(e.getKey());
            }
        }
        double norm1 = Math.sqrt(v1.values().stream().mapToDouble(v -> v * v).sum());
        double norm2 = Math.sqrt(v2.values().stream().mapToDouble(v -> v * v).sum());
        return (norm1 == 0 || norm2 == 0) ? 0.0 : dot / (norm1 * norm2);
    }

    private String resolveMatchLevel(int score) {
        if (score >= 75) return "Strong Match";
        if (score >= 50) return "Good Match";
        if (score >= 30) return "Partial Match";
        return "Low Match";
    }

    private String buildSummary(int score, String jobTitle, List<String> matched, List<String> missing) {
        if (score == 0) {
            return "Could not extract readable text from the uploaded PDF. Please ensure the resume is a text-based PDF.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(resolveMatchLevel(score)).append(" (").append(score).append("%) for ").append(jobTitle).append(". ");
        if (!matched.isEmpty()) {
            sb.append("Strong alignment on ").append(String.join(", ", matched.subList(0, Math.min(4, matched.size())))).append(". ");
        }
        if (!missing.isEmpty()) {
            sb.append("Consider highlighting or verifying experience with ").append(String.join(", ", missing.subList(0, Math.min(3, missing.size())))).append(".");
        } else {
            sb.append("Covers all key technical requirements listed in the job description.");
        }
        return sb.toString();
    }

    private String formatSkill(String skill) {
        if (skill.equals("ui/ux") || skill.equals("ai") || skill.equals("nlp") || skill.equals("seo") || skill.equals("sql") || skill.equals("aws") || skill.equals("gcp") || skill.equals("jwt") || skill.equals("ci/cd")) {
            return skill.toUpperCase(Locale.ROOT);
        }
        return Arrays.stream(skill.split(" "))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
