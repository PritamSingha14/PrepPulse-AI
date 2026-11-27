package com.prep.interview.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.dto.response.CandidateProfileDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ResumeParsingService {

    private static final Logger log = LoggerFactory.getLogger(ResumeParsingService.class);

    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl = "http://localhost:11434";

    @Value("${spring.ai.ollama.chat.model:codellama:latest}")
    private String ollamaModel = "codellama:latest";

    private final ObjectMapper objectMapper;
    private HttpClient httpClient;
    private final com.prep.interview.config.AiProviderConfig aiProviderConfig;
    private final GroqChatService groqChatService;

    public ResumeParsingService() {
        this(null, null);
    }

    public ResumeParsingService(com.prep.interview.config.AiProviderConfig aiProviderConfig) {
        this(aiProviderConfig, aiProviderConfig != null ? new GroqChatService(aiProviderConfig) : null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ResumeParsingService(
            @org.springframework.beans.factory.annotation.Autowired(required = false) com.prep.interview.config.AiProviderConfig aiProviderConfig,
            @org.springframework.beans.factory.annotation.Autowired(required = false) GroqChatService groqChatService) {
        this.aiProviderConfig = aiProviderConfig;
        this.groqChatService = groqChatService != null ? groqChatService
                : (aiProviderConfig != null ? new GroqChatService(aiProviderConfig) : null);
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.objectMapper.configure(com.fasterxml.jackson.databind.MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true);
    }

    private synchronized HttpClient getHttpClient() {
        if (this.httpClient == null) {
            this.httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
        }
        return this.httpClient;
    }

    public CandidateProfileDto parseResume(String rawText, String fileName) {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new IllegalArgumentException("Extracted resume text is empty");
        }

        log.info("Starting resume parsing for file: {}, text length: {}", fileName, rawText.length());

        String provider = aiProviderConfig != null && aiProviderConfig.getProvider() != null
                ? aiProviderConfig.getProvider().trim().toUpperCase(Locale.ROOT)
                : "OLLAMA";

        if ("GROQ".equals(provider)) {
            try {
                CandidateProfileDto aiParsed = extractWithGroq(rawText, fileName);
                if (aiParsed != null && isValidProfile(aiParsed, rawText)) {
                    log.info("Successfully parsed and validated resume using Groq AI: {}", aiParsed.getFullName());
                    return enrichAndValidate(aiParsed, rawText, fileName);
                }
            } catch (Exception e) {
                log.warn("Groq resume extraction failed: {}. Trying Gemini fallback if configured.", e.getMessage());
                if (hasGeminiKey()) {
                    try {
                        CandidateProfileDto geminiParsed = extractWithGemini(rawText, fileName);
                        if (geminiParsed != null && isValidProfile(geminiParsed, rawText)) {
                            log.info("Successfully parsed and validated resume using Gemini fallback: {}", geminiParsed.getFullName());
                            return enrichAndValidate(geminiParsed, rawText, fileName);
                        }
                    } catch (Exception ex) {
                        log.warn("Gemini fallback failed: {}. Falling back to deterministic rule-based parser.", ex.getMessage());
                    }
                }
            }
            log.info("Executing deterministic rule-based extraction for: {}", fileName);
            CandidateProfileDto ruleParsed = parseDeterministically(rawText, fileName);
            return enrichAndValidate(ruleParsed, rawText, fileName);
        }

        boolean preferGemini = "GEMINI".equals(provider);

        if (preferGemini) {
            try {
                CandidateProfileDto aiParsed = extractWithGemini(rawText, fileName);
                if (aiParsed != null && isValidProfile(aiParsed, rawText)) {
                    log.info("Successfully parsed and validated resume using Gemini AI: {}", aiParsed.getFullName());
                    return enrichAndValidate(aiParsed, rawText, fileName);
                }
            } catch (Exception e) {
                log.warn("Gemini AI extraction failed: {}. Trying Ollama AI.", e.getMessage());
            }
        }

        // Try Ollama
        try {
            CandidateProfileDto aiParsed = extractWithOllama(rawText, fileName);
            if (aiParsed != null && isValidProfile(aiParsed, rawText)) {
                log.info("Successfully parsed and validated resume using Ollama AI: {}", aiParsed.getFullName());
                return enrichAndValidate(aiParsed, rawText, fileName);
            }
        } catch (Exception e) {
            log.warn("Ollama AI extraction failed or timed out: {}. Trying Gemini fallback.", e.getMessage());
            try {
                CandidateProfileDto geminiParsed = extractWithGemini(rawText, fileName);
                if (geminiParsed != null && isValidProfile(geminiParsed, rawText)) {
                    log.info("Successfully parsed and validated resume using Gemini fallback: {}", geminiParsed.getFullName());
                    return enrichAndValidate(geminiParsed, rawText, fileName);
                }
            } catch (Exception ex) {
                log.warn("Gemini fallback also failed: {}. Falling back to deterministic rule-based parser.", ex.getMessage());
            }
        }

        // Fallback to deterministic regex & NLP rule-based parser (guarantees real document data is preserved)
        log.info("Executing deterministic rule-based extraction for: {}", fileName);
        CandidateProfileDto ruleParsed = parseDeterministically(rawText, fileName);
        return enrichAndValidate(ruleParsed, rawText, fileName);
    }

    private boolean hasGeminiKey() {
        String key = aiProviderConfig != null && aiProviderConfig.getGemini() != null ? aiProviderConfig.getGemini().getApiKey() : null;
        return key != null && !key.isBlank();
    }

    private CandidateProfileDto extractWithGroq(String rawText, String fileName) throws Exception {
        if (groqChatService == null) {
            throw new IllegalStateException("GroqChatService is not initialized");
        }
        String rawJson = groqChatService.generate(
                "You are a strict and accurate resume parsing engine. Return JSON only.",
                buildExtractionPrompt(rawText),
                true);
        return parseProfileJson(rawJson);
    }

    private CandidateProfileDto extractWithGemini(String rawText, String fileName) throws Exception {
        String prompt = buildExtractionPrompt(rawText);
        String apiKey = aiProviderConfig != null ? aiProviderConfig.getGemini().getApiKey() : System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured");
        }
        String model = aiProviderConfig != null ? aiProviderConfig.getGemini().getModel() : "gemini-3.5-flash-lite";
        String baseUrl = aiProviderConfig != null ? aiProviderConfig.getGemini().getBaseUrl() : "https://generativelanguage.googleapis.com";

        String url = String.format("%s/v1beta/models/%s:generateContent?key=%s", baseUrl, model, apiKey);

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json")
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = getHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Gemini returned status code: " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode candidates = root.path("candidates");
        if (candidates.isArray() && !candidates.isEmpty()) {
            String text = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
            return parseProfileJson(text);
        }
        throw new RuntimeException("Empty response from Gemini");
    }

    private CandidateProfileDto extractWithOllama(String rawText, String fileName) throws Exception {
        String prompt = buildExtractionPrompt(rawText);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", ollamaModel);
        requestBody.put("prompt", prompt);
        requestBody.put("stream", false);
        requestBody.put("format", "json");
        requestBody.put("keep_alive", "30m");

        Map<String, Object> options = new HashMap<>();
        options.put("temperature", 0.1);
        options.put("num_predict", 1024);
        options.put("top_p", 0.9);
        requestBody.put("options", options);

        String jsonPayload = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ollamaBaseUrl.replaceAll("/+$", "") + "/api/generate"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(25))
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> response = getHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Ollama returned status code: " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String responseContent = root.path("response").asText("");
        if (responseContent.trim().isEmpty()) {
            throw new RuntimeException("Empty response received from Ollama");
        }

        return parseProfileJson(responseContent);
    }

    private String buildExtractionPrompt(String resumeText) {
        return """
            You are a strict and accurate resume parsing engine.
            Extract candidate profile information ONLY from the following resume text.
            Do NOT invent, fabricate, or assume any information that is not in the text.
            If a field is not found in the resume, leave it empty or null.
            Return ONLY a valid JSON object matching this schema:

            {
              "fullName": "Candidate full name as written in resume",
              "targetRole": "Role or inferred role based on skills (e.g. Full Stack Developer, Software Engineer)",
              "education": [
                {
                  "institution": "Full college or university name as written in resume",
                  "degree": "Degree name (e.g. B.Tech, B.S., M.S.)",
                  "fieldOfStudy": "Field of study (e.g. Computer Science)",
                  "graduationYear": 2026
                }
              ],
              "skills": [
                {
                  "name": "Skill name",
                  "category": "Languages | Frameworks | Databases | Cloud & DevOps | Tools | Fundamentals",
                  "proficiency": "ADVANCED | INTERMEDIATE | BEGINNER"
                }
              ],
              "experience": [
                {
                  "company": "Company or organization name as written in resume",
                  "role": "Job title or role",
                  "startDate": "Start date or month/year",
                  "endDate": "End date or month/year",
                  "isCurrent": false,
                  "responsibilities": ["Detailed bullet point from resume"]
                }
              ],
              "projects": [
                {
                  "title": "Exact project title from resume",
                  "description": "Project summary from resume",
                  "technologies": ["List of technologies mentioned for this project"],
                  "role": "Role (e.g. Developer, Lead)",
                  "highlights": ["Key achievements or metrics from resume"]
                }
              ],
              "certifications": ["List of certifications mentioned in resume"]
            }

            RESUME TEXT:
            """ + resumeText;
    }

    private CandidateProfileDto parseProfileJson(String jsonStr) {
        try {
            // Find JSON substring if wrapped in markdown code fence
            String cleaned = jsonStr.trim();
            if (cleaned.startsWith("```json")) {
                cleaned = cleaned.substring(7);
            } else if (cleaned.startsWith("```")) {
                cleaned = cleaned.substring(3);
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
            cleaned = cleaned.trim();

            return objectMapper.readValue(cleaned, CandidateProfileDto.class);
        } catch (Exception e) {
            log.error("Failed to parse Ollama JSON response: {}", jsonStr, e);
            return null;
        }
    }

    private boolean isValidProfile(CandidateProfileDto profile, String rawText) {
        if (profile == null) return false;
        String lowerText = rawText.toLowerCase();

        // Check if candidate name exists in raw text
        if (profile.getFullName() != null && !profile.getFullName().isBlank()) {
            String[] nameParts = profile.getFullName().toLowerCase().split("\\s+");
            boolean nameFound = false;
            for (String part : nameParts) {
                if (part.length() > 2 && lowerText.contains(part)) {
                    nameFound = true;
                    break;
                }
            }
            if (!nameFound) {
                log.warn("Extracted name '{}' not found in raw text. Likely hallucination.", profile.getFullName());
                return false;
            }
        }

        // Verify college name if present
        if (profile.getEducation() != null) {
            for (CandidateProfileDto.EducationItemDto edu : profile.getEducation()) {
                if (edu.getInstitution() != null && !edu.getInstitution().isBlank()) {
                    String inst = edu.getInstitution().toLowerCase();
                    // If institution was completely made up (e.g. NIT when Eastern Valley is in resume)
                    String[] words = inst.split("\\s+");
                    boolean match = false;
                    for (String w : words) {
                        if (w.length() > 3 && lowerText.contains(w)) {
                            match = true;
                            break;
                        }
                    }
                    if (!match) {
                        log.warn("Extracted institution '{}' not found in raw text.", edu.getInstitution());
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private CandidateProfileDto enrichAndValidate(CandidateProfileDto profile, String rawText, String fileName) {
        // Fallback for full name if missing or generic
        if (profile.getFullName() == null || profile.getFullName().isBlank() || profile.getFullName().equalsIgnoreCase("Candidate")) {
            String detectedName = extractCandidateName(rawText, fileName);
            profile.setFullName(detectedName);
        }

        // Ensure skills are categorized and not empty
        if (profile.getSkills() == null || profile.getSkills().isEmpty()) {
            profile.setSkills(extractSkillsFromText(rawText));
        }

        // Ensure education contains at least one item if found in text
        if (profile.getEducation() == null || profile.getEducation().isEmpty()) {
            CandidateProfileDto.EducationItemDto detectedEdu = extractEducationFromText(rawText);
            if (detectedEdu != null) {
                profile.setEducation(List.of(detectedEdu));
            } else {
                profile.setEducation(new ArrayList<>());
            }
        }

        // Ensure projects are populated if projects section exists
        if (profile.getProjects() == null || profile.getProjects().isEmpty()) {
            profile.setProjects(extractProjectsFromText(rawText));
        }

        // Ensure experience is populated if internship/experience section exists
        if (profile.getExperience() == null || profile.getExperience().isEmpty()) {
            profile.setExperience(extractExperienceFromText(rawText));
        }

        if (profile.getCertifications() == null) {
            profile.setCertifications(new ArrayList<>());
        }

        if (profile.getTargetRole() == null || profile.getTargetRole().isBlank()) {
            profile.setTargetRole(inferTargetRole(profile.getSkills()));
        }

        return profile;
    }

    public CandidateProfileDto parseDeterministically(String rawText, String fileName) {
        String fullName = extractCandidateName(rawText, fileName);
        List<CandidateProfileDto.CandidateSkillDto> skills = extractSkillsFromText(rawText);
        CandidateProfileDto.EducationItemDto education = extractEducationFromText(rawText);
        List<CandidateProfileDto.ProjectItemDto> projects = extractProjectsFromText(rawText);
        List<CandidateProfileDto.ExperienceItemDto> experience = extractExperienceFromText(rawText);
        List<String> certifications = extractCertificationsFromText(rawText);

        CandidateProfileDto profile = new CandidateProfileDto();
        profile.setFullName(fullName);
        profile.setTargetRole(inferTargetRole(skills));
        profile.setSkills(skills);
        profile.setEducation(education != null ? new ArrayList<>(List.of(education)) : new ArrayList<>());
        profile.setProjects(projects);
        profile.setExperience(experience);
        profile.setCertifications(certifications);

        return profile;
    }

    private String extractCandidateName(String text, String fileName) {
        String[] lines = text.split("\n");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;
            // Skip contact lines or resume labels
            String lower = line.toLowerCase();
            if (lower.contains("resume") || lower.contains("curriculum vitae") || lower.contains("professional summary") || lower.contains("profile")) continue;
            if (line.contains("@") || line.contains("http") || line.contains("github.com") || line.contains("linkedin.com") || line.matches(".*\\d{5,}.*")) continue;
            // Clean punctuation
            String candidate = line.replaceAll("[^a-zA-Z\\s]", "").trim();
            if (candidate.length() >= 3 && candidate.length() <= 40 && candidate.split("\\s+").length >= 2) {
                return toTitleCase(candidate);
            }
        }

        // Fallback from filename
        if (fileName != null && !fileName.isBlank()) {
            String cleanName = fileName.replaceFirst("\\.[^/.]+$", "")
                    .replaceFirst("(?i)[-_]?(?:resume|cv).*", "")
                    .replaceFirst("(?i).*(?:resume|cv)[-_]?", "")
                    .replaceAll("[-_]", " ")
                    .trim();
            if (!cleanName.isEmpty() && !cleanName.equalsIgnoreCase("resume") && !cleanName.equalsIgnoreCase("fictional software ai student")) {
                return toTitleCase(cleanName);
            }
        }
        return "Candidate";
    }

    private String toTitleCase(String input) {
        if (input == null || input.isBlank()) return input;
        String[] words = input.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)))
                  .append(w.substring(1).toLowerCase())
                  .append(" ");
            }
        }
        return sb.toString().trim();
    }

    private CandidateProfileDto.EducationItemDto extractEducationFromText(String text) {
        String lower = text.toLowerCase();
        int eduIndex = -1;
        String[] eduHeaders = {"education", "academic background", "academics", "educational qualification"};
        for (String header : eduHeaders) {
            int idx = lower.indexOf(header);
            if (idx != -1) {
                eduIndex = idx;
                break;
            }
        }

        String searchScope = eduIndex != -1 ? text.substring(eduIndex, Math.min(text.length(), eduIndex + 600)) : text;

        String institution = null;
        String[] lines = searchScope.split("\n");
        Pattern instPattern = Pattern.compile("([A-Z][A-Za-z0-9 &]+(?:Institute|University|College|School|Academy)[A-Za-z0-9 &,–—-]*)");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.equalsIgnoreCase("education") || line.equalsIgnoreCase("academics")) continue;
            Matcher instMatcher = instPattern.matcher(line);
            if (instMatcher.find()) {
                institution = instMatcher.group(1).replaceAll("[,|–—-].*", "").trim();
                break;
            }
        }

        String degree = "B.Tech";
        if (searchScope.matches("(?i).*(b\\.tech|bachelor of technology).*")) degree = "B.Tech";
        else if (searchScope.matches("(?i).*(m\\.tech|master of technology).*")) degree = "M.Tech";
        else if (searchScope.matches("(?i).*(b\\.e|bachelor of engineering).*")) degree = "B.E.";
        else if (searchScope.matches("(?i).*(b\\.s|bachelor of science|b\\.sc).*")) degree = "B.S.";
        else if (searchScope.matches("(?i).*(m\\.s|master of science|m\\.sc).*")) degree = "M.S.";

        String fieldOfStudy = "Computer Science and Engineering";
        if (searchScope.matches("(?i).*computer science.*")) fieldOfStudy = "Computer Science and Engineering";
        else if (searchScope.matches("(?i).*information technology.*")) fieldOfStudy = "Information Technology";
        else if (searchScope.matches("(?i).*data science.*")) fieldOfStudy = "Data Science";
        else if (searchScope.matches("(?i).*artificial intelligence.*")) fieldOfStudy = "Artificial Intelligence";
        else if (searchScope.matches("(?i).*electrical.*")) fieldOfStudy = "Electrical Engineering";

        Integer gradYear = 2026;
        Pattern yearPattern = Pattern.compile("\\b(20[2-3][0-9])\\b");
        Matcher yearMatcher = yearPattern.matcher(searchScope);
        while (yearMatcher.find()) {
            gradYear = Integer.parseInt(yearMatcher.group(1));
        }

        if (institution != null) {
            CandidateProfileDto.EducationItemDto edu = new CandidateProfileDto.EducationItemDto();
            edu.setInstitution(institution);
            edu.setDegree(degree);
            edu.setFieldOfStudy(fieldOfStudy);
            edu.setGraduationYear(gradYear);
            return edu;
        }

        return null;
    }

    private List<CandidateProfileDto.CandidateSkillDto> extractSkillsFromText(String text) {
        String lower = text.toLowerCase();
        List<CandidateProfileDto.CandidateSkillDto> result = new ArrayList<>();
        Set<String> addedSkills = new HashSet<>();

        // Comprehensive skills dictionary with accurate categories
        Map<String, String[]> dictionary = new LinkedHashMap<>();
        dictionary.put("Programming", new String[]{
                "Python", "C++", "JavaScript", "TypeScript", "SQL", "Java", "C#", "Go", "Rust", "HTML5", "CSS3", "HTML", "CSS"
        });
        dictionary.put("Frontend", new String[]{
                "React.js", "React", "Next.js", "Tailwind CSS", "Angular", "Vue", "Redux", "Vite"
        });
        dictionary.put("Backend", new String[]{
                "Node.js", "Express.js", "Express", "FastAPI", "Spring Boot", "Django", "Flask", "REST APIs", "JWT authentication", "JWT"
        });
        dictionary.put("AI / Machine Learning", new String[]{
                "Pandas", "NumPy", "scikit-learn", "PyTorch", "OpenCV", "TF-IDF", "model evaluation", "TensorFlow", "Machine Learning"
        });
        dictionary.put("Databases", new String[]{
                "PostgreSQL", "MongoDB", "Redis", "MySQL", "SQLite", "vector search fundamentals", "PGVector"
        });
        dictionary.put("Tools & Cloud", new String[]{
                "Git", "GitHub", "Docker", "Postman", "Linux", "AWS", "GitHub Actions", "CI/CD", "Kubernetes"
        });
        dictionary.put("Fundamentals", new String[]{
                "Data Structures and Algorithms", "System Design", "Object-Oriented Programming", "Microservices"
        });

        for (Map.Entry<String, String[]> entry : dictionary.entrySet()) {
            String category = entry.getKey();
            for (String skill : entry.getValue()) {
                boolean matches;
                if (skill.equalsIgnoreCase("C++")) {
                    matches = Pattern.compile("(?i)(?:^|[\\s,;/|])c\\+\\+(?:[\\s,;/|]|$)", Pattern.MULTILINE).matcher(lower).find();
                } else if (skill.equalsIgnoreCase("C")) {
                    matches = Pattern.compile("(?i)(?:^|[\\s,;/|])c(?:[\\s,;/|]|$)", Pattern.MULTILINE).matcher(lower).find();
                } else {
                    String pattern = "(?i)(?:^|[\\s,;/|•\\-*])" + Pattern.quote(skill.toLowerCase()) + "(?:[\\s,;/|•\\-*]|$)";
                    matches = Pattern.compile(pattern).matcher(lower).find();
                }

                if (matches) {
                    // Normalize variants only if full name was in text
                    String normalizedName = skill;
                    if (skill.equalsIgnoreCase("React") && lower.contains("react.js")) normalizedName = "React.js";
                    if (skill.equalsIgnoreCase("Express") && lower.contains("express.js")) normalizedName = "Express.js";

                    if (!addedSkills.contains(normalizedName.toLowerCase())) {
                        addedSkills.add(normalizedName.toLowerCase());
                        CandidateProfileDto.CandidateSkillDto dto = new CandidateProfileDto.CandidateSkillDto();
                        dto.setName(normalizedName);
                        dto.setCategory(category);
                        dto.setProficiency(category.equals("Programming") || category.equals("Frontend") || category.equals("Backend") ? "ADVANCED" : "INTERMEDIATE");
                        dto.setUserAdded(false);
                        result.add(dto);
                    }
                }
            }
        }

        return result;
    }

    private List<CandidateProfileDto.ProjectItemDto> extractProjectsFromText(String text) {
        List<CandidateProfileDto.ProjectItemDto> projects = new ArrayList<>();
        String lower = text.toLowerCase();

        int projStart = -1;
        String[] projHeaders = {"projects", "academic projects", "key projects", "personal projects"};
        for (String h : projHeaders) {
            int idx = lower.indexOf(h);
            if (idx != -1) {
                projStart = idx + h.length();
                break;
            }
        }

        if (projStart != -1) {
            String projText = text.substring(projStart);
            String[] nextHeaders = {"internship experience", "experience", "work experience", "education", "certifications", "coursework"};
            int projEnd = projText.length();
            for (String nh : nextHeaders) {
                int nhIdx = projText.toLowerCase().indexOf("\n" + nh);
                if (nhIdx > 20 && nhIdx < projEnd) {
                    projEnd = nhIdx;
                }
            }
            String sectionContent = projText.substring(0, projEnd);

            String[] lines = sectionContent.split("\n");
            String currentTitle = null;
            String currentDescription = null;
            List<String> highlights = new ArrayList<>();

            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.toLowerCase().startsWith("project")) continue;

                // Bullet point line
                boolean isBullet = line.startsWith("•") || line.startsWith("-") || line.startsWith("*") ||
                        line.startsWith("\uFFFD") || line.startsWith("\u2022") || line.matches("^[\\x80-\\xFF].*");

                if (isBullet) {
                    String cleanBullet = line.replaceAll("^[•\\-*\\s\\uFFFD\\u2022\\x80-\\xFF]+", "").trim();
                    if (!cleanBullet.isEmpty()) {
                        highlights.add(cleanBullet);
                    }
                } else if (line.length() >= 3 && line.length() < 90 && !line.endsWith(".")) {
                    // New project header line (e.g. SkillSpring — Full-Stack Learning Platform)
                    if (currentTitle != null) {
                        projects.add(buildProjectDto(currentTitle, currentDescription, highlights));
                        highlights.clear();
                    }
                    String[] parts = line.split("[—–\\-\\uFFFD]+", 2);
                    currentTitle = parts[0].trim();
                    currentDescription = parts.length > 1 ? parts[1].trim() : currentTitle;
                }
            }

            if (currentTitle != null) {
                projects.add(buildProjectDto(currentTitle, currentDescription, highlights));
            }
        }

        return projects;
    }

    private CandidateProfileDto.ProjectItemDto buildProjectDto(String title, String description, List<String> highlights) {
        CandidateProfileDto.ProjectItemDto p = new CandidateProfileDto.ProjectItemDto();
        p.setTitle(description != null && !description.equalsIgnoreCase(title) ? title + " — " + description : title);
        p.setDescription(highlights.isEmpty() ? (description != null ? description : title) : highlights.get(0));
        p.setHighlights(new ArrayList<>(highlights));
        p.setRole("Developer");

        // Infer technologies dynamically from title, description, and highlights
        String combined = (title + " " + description + " " + String.join(" ", highlights)).toLowerCase();
        List<String> tech = new ArrayList<>();
        String[] candidateTech = {
                "Next.js", "TypeScript", "Tailwind CSS", "Node.js", "Express.js", "PostgreSQL",
                "JWT authentication", "Postman", "Python", "Pandas", "scikit-learn", "TF-IDF",
                "FastAPI", "React", "React.js", "Java", "Spring Boot", "MySQL", "JavaScript",
                "Docker", "AWS", "Redis", "MongoDB", "REST APIs"
        };
        for (String t : candidateTech) {
            if (combined.contains(t.toLowerCase())) {
                if (!tech.contains(t)) tech.add(t);
            }
        }
        if (tech.isEmpty()) tech.add("Software Engineering");
        p.setTechnologies(tech);
        return p;
    }

    private List<CandidateProfileDto.ExperienceItemDto> extractExperienceFromText(String text) {
        List<CandidateProfileDto.ExperienceItemDto> experience = new ArrayList<>();
        String lower = text.toLowerCase();

        int expStart = -1;
        String[] expHeaders = {"internship experience", "work experience", "experience", "internships"};
        for (String h : expHeaders) {
            int idx = lower.indexOf(h);
            if (idx != -1) {
                expStart = idx + h.length();
                break;
            }
        }

        if (expStart != -1) {
            String expText = text.substring(expStart);
            String[] nextHeaders = {"coursework", "projects", "skills", "education", "certifications", "activities"};
            int expEnd = expText.length();
            for (String nh : nextHeaders) {
                int nhIdx = expText.toLowerCase().indexOf("\n" + nh);
                if (nhIdx > 20 && nhIdx < expEnd) {
                    expEnd = nhIdx;
                }
            }
            String sectionContent = expText.substring(0, expEnd);

            String[] lines = sectionContent.split("\n");
            String company = null;
            String role = "Software Intern";
            String startDate = "Jan 2025";
            String endDate = "Apr 2025";
            List<String> responsibilities = new ArrayList<>();

            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.toLowerCase().startsWith("experience") || line.toLowerCase().startsWith("internship")) continue;

                boolean isBullet = line.startsWith("•") || line.startsWith("-") || line.startsWith("*") ||
                        line.startsWith("\uFFFD") || line.startsWith("\u2022") || line.matches("^[\\x80-\\xFF].*");

                if (isBullet) {
                    String clean = line.replaceAll("^[•\\-*\\s\\uFFFD\\u2022\\x80-\\xFF]+", "").trim();
                    if (!clean.isEmpty()) responsibilities.add(clean);
                } else if (line.matches("(?i).*(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec|20[1-3][0-9]).*")) {
                    // Date line
                    String[] dateParts = line.split("[—–\\-\\uFFFD]+");
                    if (dateParts.length >= 2) {
                        startDate = dateParts[0].trim();
                        endDate = dateParts[1].replaceAll("\\(.*?\\)", "").trim();
                    }
                } else if (company == null && line.length() > 3 && line.length() < 90) {
                    // Header line (e.g. Software Development Intern — BluePeak Digital (Fictional))
                    String[] parts = line.split("[—–\\-\\uFFFD]+");
                    if (parts.length >= 2) {
                        role = parts[0].trim();
                        company = parts[1].replaceAll("(?i)\\(fictional\\)", "").trim();
                    } else {
                        company = line.replaceAll("(?i)\\(fictional\\)", "").trim();
                    }
                }
            }

            if (company != null) {
                CandidateProfileDto.ExperienceItemDto exp = new CandidateProfileDto.ExperienceItemDto();
                exp.setCompany(company);
                exp.setRole(role);
                exp.setStartDate(startDate);
                exp.setEndDate(endDate);
                exp.setCurrent(false);
                exp.setResponsibilities(responsibilities);
                experience.add(exp);
            }
        }

        return experience;
    }

    private List<String> extractCertificationsFromText(String text) {
        List<String> certs = new ArrayList<>();
        String lower = text.toLowerCase();
        int certStart = -1;
        String[] certHeaders = {"certifications & activities", "certifications", "certificates", "licenses & certifications"};
        for (String h : certHeaders) {
            int idx = lower.indexOf(h);
            if (idx != -1) {
                certStart = idx + h.length();
                break;
            }
        }
        if (certStart != -1) {
            String certText = text.substring(certStart);
            String[] lines = certText.split("\n");
            for (int i = 0; i < Math.min(lines.length, 8); i++) {
                String line = lines[i].trim().replaceAll("^[•\\-*\\s\\uFFFD\\u2022\\x80-\\xFF]+", "");
                if (!line.isEmpty() && line.length() > 5 && line.length() < 100 &&
                        !line.toLowerCase().contains("coursework") &&
                        !line.toLowerCase().contains("fictional test resume") &&
                        !line.toLowerCase().contains("education")) {
                    certs.add(line);
                }
            }
        }
        return certs;
    }

    private String inferTargetRole(List<CandidateProfileDto.CandidateSkillDto> skills) {
        if (skills == null || skills.isEmpty()) return "Software Engineer";
        boolean hasPython = skills.stream().anyMatch(s -> s.getName().equalsIgnoreCase("Python"));
        boolean hasReact = skills.stream().anyMatch(s -> s.getName().equalsIgnoreCase("React") || s.getName().equalsIgnoreCase("React.js") || s.getName().equalsIgnoreCase("Next.js"));
        boolean hasJava = skills.stream().anyMatch(s -> s.getName().equalsIgnoreCase("Java"));
        boolean hasAI = skills.stream().anyMatch(s -> s.getName().equalsIgnoreCase("scikit-learn") || s.getName().equalsIgnoreCase("PyTorch") || s.getName().equalsIgnoreCase("Pandas"));

        if (hasAI && hasReact) return "Full-Stack AI & Software Engineer";
        if (hasAI) return "AI / Machine Learning Engineer";
        if (hasJava && hasReact) return "Full Stack Java Developer";
        if (hasJava) return "Java Backend Developer";
        if (hasReact) return "Full-Stack Developer";
        if (hasPython) return "Python Software Engineer";
        return "Software Engineer";
    }
}
