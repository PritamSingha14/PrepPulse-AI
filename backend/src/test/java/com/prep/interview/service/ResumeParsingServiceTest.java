package com.prep.interview.service;

import com.prep.interview.dto.response.CandidateProfileDto;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ResumeParsingServiceTest {

    private PdfTextExtractorService pdfTextExtractorService;
    private ResumeParsingService resumeParsingService;

    @BeforeEach
    void setUp() {
        pdfTextExtractorService = new PdfTextExtractorService();
        resumeParsingService = new ResumeParsingService();
    }

    @Test
    @DisplayName("Verify accurate resume parsing for Aarav Sharma from PDF bytes")
    void testAaravSharmaResumeExtraction() throws Exception {
        // 1. Create a synthetic PDF containing Aarav Sharma's exact resume text
        byte[] pdfBytes = createSampleAaravSharmaPdf();

        // 2. Extract text with PdfTextExtractorService
        String extractedText = pdfTextExtractorService.extractTextFromPdf(pdfBytes);
        assertNotNull(extractedText, "Extracted text should not be null");
        assertTrue(extractedText.contains("Aarav Sharma"), "Text must contain Aarav Sharma");
        assertTrue(extractedText.contains("Eastern Valley Institute of Technology"), "Text must contain Eastern Valley Institute of Technology");
        assertTrue(extractedText.contains("TaskFlow"), "Text must contain TaskFlow");
        assertTrue(extractedText.contains("CampusConnect"), "Text must contain CampusConnect");
        assertTrue(extractedText.contains("BlueOak Technologies"), "Text must contain BlueOak Technologies");

        // 3. Parse resume with ResumeParsingService
        CandidateProfileDto profile = resumeParsingService.parseResume(extractedText, "Aarav_Sharma_Resume.pdf");

        // 4. Assertions ensuring 0 fabricated data
        assertNotNull(profile);
        assertEquals("Aarav Sharma", profile.getFullName(), "Candidate name must match Aarav Sharma");

        // Education assertion: Must be Eastern Valley Institute of Technology
        assertNotNull(profile.getEducation(), "Education list must not be null");
        assertFalse(profile.getEducation().isEmpty(), "Education list must not be empty");
        CandidateProfileDto.EducationItemDto edu = profile.getEducation().get(0);
        assertTrue(edu.getInstitution().contains("Eastern Valley Institute"),
                "Institution must be Eastern Valley Institute of Technology, got: " + edu.getInstitution());
        assertFalse(edu.getInstitution().toLowerCase().contains("national institute"),
                "Must NOT contain fabricated National Institute of Technology");

        // Project assertions: Must be TaskFlow and CampusConnect
        assertNotNull(profile.getProjects(), "Projects list must not be null");
        List<String> projectTitles = profile.getProjects().stream()
                .map(CandidateProfileDto.ProjectItemDto::getTitle)
                .toList();

        assertTrue(projectTitles.stream().anyMatch(t -> t.contains("TaskFlow")),
                "Must contain TaskFlow project");
        assertTrue(projectTitles.stream().anyMatch(t -> t.contains("CampusConnect")),
                "Must contain CampusConnect project");

        for (String title : projectTitles) {
            assertFalse(title.contains("Distributed Task Scheduling Engine"),
                    "Must NOT contain fabricated Distributed Task Scheduling Engine");
            assertFalse(title.contains("Contextual Resume RAG Matcher"),
                    "Must NOT contain fabricated Contextual Resume RAG Matcher");
        }

        // Experience assertions: Must be BlueOak Technologies
        assertNotNull(profile.getExperience(), "Experience list must not be null");
        assertFalse(profile.getExperience().isEmpty(), "Experience list must not be empty");
        CandidateProfileDto.ExperienceItemDto exp = profile.getExperience().get(0);
        assertTrue(exp.getCompany().contains("BlueOak"),
                "Company must be BlueOak Technologies, got: " + exp.getCompany());
        assertFalse(exp.getCompany().contains("TechNovus"),
                "Must NOT contain fabricated TechNovus Solutions");

        // Skills assertions: Must include Java, Python, JavaScript, SQL, React, Spring Boot, PostgreSQL, MySQL
        assertNotNull(profile.getSkills(), "Skills list must not be null");
        List<String> skillNames = profile.getSkills().stream()
                .map(CandidateProfileDto.CandidateSkillDto::getName)
                .toList();

        assertTrue(skillNames.contains("Java"), "Must contain Java");
        assertTrue(skillNames.contains("Python"), "Must contain Python");
        assertTrue(skillNames.contains("JavaScript"), "Must contain JavaScript");
        assertTrue(skillNames.contains("SQL"), "Must contain SQL");
        assertTrue(skillNames.contains("React") || skillNames.contains("React.js"), "Must contain React");
        assertTrue(skillNames.contains("Spring Boot"), "Must contain Spring Boot");
        assertTrue(skillNames.contains("PostgreSQL"), "Must contain PostgreSQL");
        assertTrue(skillNames.contains("MySQL"), "Must contain MySQL");

        System.out.println("TEST PASSED: Resume extracted with 100% fidelity. No fabricated mock data detected!");
    }

    @Test
    @DisplayName("Verify accurate resume parsing for Kavya Menon from actual fictional_software_ai_student_resume.pdf")
    void testKavyaMenonResumeExtraction() throws Exception {
        java.nio.file.Path pdfPath = java.nio.file.Paths.get("..", "fictional_software_ai_student_resume.pdf");
        if (!java.nio.file.Files.exists(pdfPath)) {
            pdfPath = java.nio.file.Paths.get("C:\\Users\\14pri\\.gemini\\antigravity\\scratch\\ai-interview-platform\\fictional_software_ai_student_resume.pdf");
        }
        assertTrue(java.nio.file.Files.exists(pdfPath), "Kavya Menon resume PDF file must exist on disk");

        byte[] pdfBytes = java.nio.file.Files.readAllBytes(pdfPath);
        String extractedText = pdfTextExtractorService.extractTextFromPdf(pdfBytes);
        assertNotNull(extractedText, "Extracted text should not be null");

        // Document text verification
        assertTrue(extractedText.toUpperCase().contains("KAVYA MENON"), "Text must contain KAVYA MENON");
        assertTrue(extractedText.contains("Northstar Institute of Technology"), "Text must contain Northstar Institute of Technology");
        assertTrue(extractedText.contains("SkillSpring"), "Text must contain SkillSpring");
        assertTrue(extractedText.contains("ReviewSense"), "Text must contain ReviewSense");
        assertTrue(extractedText.contains("BluePeak Digital"), "Text must contain BluePeak Digital");

        // Parse resume
        CandidateProfileDto profile = resumeParsingService.parseResume(extractedText, "fictional_software_ai_student_resume(1).pdf");
        assertNotNull(profile);

        // Candidate Identity
        assertEquals("Kavya Menon", profile.getFullName(), "Candidate name must match Kavya Menon");
        assertNotEquals("Aarav Sharma", profile.getFullName(), "Candidate name must NOT be Aarav Sharma");

        // College
        assertNotNull(profile.getEducation(), "Education list must not be null");
        assertFalse(profile.getEducation().isEmpty(), "Education list must not be empty");
        CandidateProfileDto.EducationItemDto edu = profile.getEducation().get(0);
        assertTrue(edu.getInstitution().contains("Northstar Institute of Technology"),
                "Institution must be Northstar Institute of Technology, got: " + edu.getInstitution());
        assertEquals(2026, edu.getGraduationYear(), "Graduation year must be 2026");

        // Projects
        assertNotNull(profile.getProjects(), "Projects list must not be null");
        List<String> projectTitles = profile.getProjects().stream()
                .map(CandidateProfileDto.ProjectItemDto::getTitle)
                .toList();

        assertTrue(projectTitles.stream().anyMatch(t -> t.contains("SkillSpring")),
                "Must contain SkillSpring project, got: " + projectTitles);
        assertTrue(projectTitles.stream().anyMatch(t -> t.contains("ReviewSense")),
                "Must contain ReviewSense project, got: " + projectTitles);
        assertFalse(projectTitles.stream().anyMatch(t -> t.contains("TaskFlow")),
                "Must NOT leak TaskFlow into Kavya's profile");

        // Experience
        assertNotNull(profile.getExperience(), "Experience list must not be null");
        assertFalse(profile.getExperience().isEmpty(), "Experience list must not be empty");
        CandidateProfileDto.ExperienceItemDto exp = profile.getExperience().get(0);
        assertTrue(exp.getCompany().contains("BluePeak Digital"),
                "Company must be BluePeak Digital, got: " + exp.getCompany());
        assertFalse(exp.getCompany().contains("BlueOak"),
                "Must NOT leak BlueOak Technologies into Kavya's profile");

        // Skills
        assertNotNull(profile.getSkills(), "Skills list must not be null");
        List<String> skillNames = profile.getSkills().stream()
                .map(CandidateProfileDto.CandidateSkillDto::getName)
                .map(String::toLowerCase)
                .toList();

        assertTrue(skillNames.contains("python"), "Must contain Python");
        assertTrue(skillNames.contains("c++"), "Must contain C++");
        assertTrue(skillNames.contains("javascript"), "Must contain JavaScript");
        assertTrue(skillNames.contains("typescript"), "Must contain TypeScript");
        assertTrue(skillNames.contains("sql"), "Must contain SQL");
        assertTrue(skillNames.contains("react.js") || skillNames.contains("react"), "Must contain React");
        assertTrue(skillNames.contains("next.js"), "Must contain Next.js");
        assertTrue(skillNames.contains("fastapi"), "Must contain FastAPI");
        assertTrue(skillNames.contains("scikit-learn"), "Must contain scikit-learn");
        assertTrue(skillNames.contains("postgresql"), "Must contain PostgreSQL");

        System.out.println("KAVYA MENON TEST PASSED: 100% extraction accuracy with zero data cross-contamination!");
    }

    @Test
    @DisplayName("Generate sample Aarav Sharma PDF file in project root")
    void generateSamplePdfFile() throws Exception {
        byte[] pdfBytes = createSampleAaravSharmaPdf();
        java.nio.file.Path target = java.nio.file.Paths.get("..", "Aarav_Sharma_Resume.pdf");
        java.nio.file.Files.write(target, pdfBytes);
        assertTrue(java.nio.file.Files.exists(target));
        System.out.println("Generated sample resume PDF at: " + target.toAbsolutePath());
    }

    private byte[] createSampleAaravSharmaPdf() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 14);
                stream.beginText();
                stream.newLineAtOffset(50, 750);
                stream.showText("Aarav Sharma");
                stream.endText();

                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);

                String[] lines = {
                        "Email: aarav.sharma@example.com | Phone: +91 98765 43210 | Eastern Valley",
                        "",
                        "EDUCATION",
                        "Eastern Valley Institute of Technology",
                        "Bachelor of Technology in Computer Science and Engineering (2022 - 2026)",
                        "",
                        "TECHNICAL SKILLS",
                        "Languages: Java, Python, JavaScript, SQL",
                        "Frameworks: Spring Boot, React",
                        "Databases: PostgreSQL, MySQL",
                        "",
                        "EXPERIENCE",
                        "BlueOak Technologies (Fictional)",
                        "Software Engineering Intern (June 2025 - August 2025)",
                        "• Developed microservices using Java and Spring Boot.",
                        "• Authored unit tests and optimized database queries.",
                        "",
                        "PROJECTS",
                        "TaskFlow - Collaborative Task Management Platform",
                        "• Built full-stack collaborative task management with Spring Boot, React, and PostgreSQL.",
                        "• Implemented JWT authentication and real-time board updates.",
                        "",
                        "CampusConnect - Student Resource & Discussion Portal",
                        "• University portal enabling students to share resources and connect across departments.",
                        "• Developed RESTful backend APIs with Java, Spring Boot, and MySQL."
                };

                float y = 730;
                for (String line : lines) {
                    if (!line.isEmpty()) {
                        stream.beginText();
                        stream.newLineAtOffset(50, y);
                        stream.showText(line);
                        stream.endText();
                    }
                    y -= 18;
                }
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            document.save(baos);
            return baos.toByteArray();
        }
    }
}
