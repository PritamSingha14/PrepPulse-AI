package com.prep.interview.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.dto.response.CandidateProfileDto;
import com.prep.interview.dto.response.ResumeUploadResponseDto;
import com.prep.interview.entity.CandidateProfile;
import com.prep.interview.entity.ResumeDocument;
import com.prep.interview.repository.CandidateProfileRepository;
import com.prep.interview.repository.ResumeDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class CandidateProfileService {

    private static final Logger log = LoggerFactory.getLogger(CandidateProfileService.class);

    private final CandidateProfileRepository profileRepository;
    private final ResumeDocumentRepository resumeDocumentRepository;
    private final PdfTextExtractorService pdfTextExtractorService;
    private final ResumeParsingService resumeParsingService;
    private final ResumeVectorService resumeVectorService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CandidateProfileService(CandidateProfileRepository profileRepository,
                                  ResumeDocumentRepository resumeDocumentRepository,
                                  PdfTextExtractorService pdfTextExtractorService,
                                  ResumeParsingService resumeParsingService,
                                  ResumeVectorService resumeVectorService) {
        this.profileRepository = profileRepository;
        this.resumeDocumentRepository = resumeDocumentRepository;
        this.pdfTextExtractorService = pdfTextExtractorService;
        this.resumeParsingService = resumeParsingService;
        this.resumeVectorService = resumeVectorService;
    }

    public ResumeUploadResponseDto uploadAndExtract(MultipartFile file, UUID userId) {
        long uploadStartTime = System.currentTimeMillis();
        String originalFileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume.pdf";
        String contentType = file.getContentType() != null ? file.getContentType() : "application/pdf";
        long fileSizeBytes = file.getSize();

        log.info("[RESUME_UPLOAD_STARTED] filename='{}', size={} bytes, contentType='{}'",
                originalFileName, fileSizeBytes, contentType);

        Map<String, Long> stageTimings = new LinkedHashMap<>();

        // 1. Calculate SHA-256 hash of uploaded file
        long hashStartTime = System.currentTimeMillis();
        String fileSha256 = calculateSha256(file);
        stageTimings.put("sha256_hash", System.currentTimeMillis() - hashStartTime);
        log.info("[UPLOAD SHA256] File SHA-256 hash: {}", fileSha256);

        // 2. Check if this exact file SHA-256 was already processed (deduplication & instant caching)
        Optional<ResumeDocument> existingDocOpt = resumeDocumentRepository.findFirstByFileSha256OrderByCreatedAtDesc(fileSha256);
        if (existingDocOpt.isPresent()) {
            ResumeDocument existingDoc = existingDocOpt.get();
            log.info("[RESUME_CACHE_HIT] Found existing parsed resume for SHA-256: {} (docId: {})",
                    fileSha256, existingDoc.getId());

            CandidateProfileDto cachedProfile = getProfileById(existingDoc.getCandidateProfileId());
            if (cachedProfile != null) {
                // Create an isolated profile instance for this session
                long dbSaveStart = System.currentTimeMillis();
                log.info("[DATABASE_SAVE_STARTED] Creating isolated profile from cache for user: {}", userId);
                CandidateProfile newProfile = persistCandidateProfile(cachedProfile, userId);
                long dbSaveDuration = System.currentTimeMillis() - dbSaveStart;
                log.info("[DATABASE_SAVE_COMPLETED] duration={}ms, newProfileId={}", dbSaveDuration, newProfile.getId());

                stageTimings.put("pdf_extraction", 0L);
                stageTimings.put("ai_extraction", 0L);
                stageTimings.put("embedding", 0L);
                stageTimings.put("database_save", dbSaveDuration);

                long totalDuration = System.currentTimeMillis() - uploadStartTime;
                log.info("[RESUME_PROCESSING_COMPLETED] Fast-path cache hit completed in {}ms for '{}'",
                        totalDuration, originalFileName);

                return ResumeUploadResponseDto.builder()
                        .resumeDocumentId(existingDoc.getId())
                        .originalFileName(originalFileName)
                        .contentType(contentType)
                        .fileSizeBytes(fileSizeBytes)
                        .fileSha256(fileSha256)
                        .extractedProfile(mapToDto(newProfile))
                        .stageTimingsMs(stageTimings)
                        .totalDurationMs(totalDuration)
                        .build();
            }
        }

        // 3. Extract raw text from uploaded document
        long pdfStart = System.currentTimeMillis();
        log.info("[PDF_EXTRACTION_STARTED] filename='{}'", originalFileName);
        String rawText = pdfTextExtractorService.extractText(file);
        long pdfDuration = System.currentTimeMillis() - pdfStart;
        stageTimings.put("pdf_extraction", pdfDuration);
        log.info("[PDF_EXTRACTION_COMPLETED] duration={}ms, extractedCharacters={}", pdfDuration, rawText.length());

        // 4. Run AI structured extraction
        long aiStart = System.currentTimeMillis();
        log.info("[AI_EXTRACTION_STARTED] Initiating structured extraction for: {}", originalFileName);
        CandidateProfileDto parsedDto;
        try {
            parsedDto = resumeParsingService.parseResume(rawText, originalFileName);
        } catch (Exception e) {
            log.error("AI extraction threw exception, executing deterministic parser fallback", e);
            parsedDto = resumeParsingService.parseDeterministically(rawText, originalFileName);
        }
        long aiDuration = System.currentTimeMillis() - aiStart;
        stageTimings.put("ai_extraction", aiDuration);
        log.info("[AI_EXTRACTION_COMPLETED] duration={}ms, candidate='{}', targetRole='{}', projects={}, skills={}",
                aiDuration, parsedDto.getFullName(), parsedDto.getTargetRole(),
                parsedDto.getProjects() != null ? parsedDto.getProjects().size() : 0,
                parsedDto.getSkills() != null ? parsedDto.getSkills().size() : 0);

        // 5. Database persistence (performed in isolated transaction)
        long dbStart = System.currentTimeMillis();
        log.info("[DATABASE_SAVE_STARTED] Creating candidate profile and resume document");
        CandidateProfile savedProfile = persistNewProfileAndDocument(parsedDto, rawText,
                originalFileName, contentType, fileSizeBytes, fileSha256, userId);
        long dbDuration = System.currentTimeMillis() - dbStart;
        stageTimings.put("database_save", dbDuration);
        log.info("[DATABASE_SAVE_COMPLETED] duration={}ms, savedProfileId={}, resumeDocId={}",
                dbDuration, savedProfile.getId(), savedProfile.getResumeDocumentId());

        // 6. Store embeddings in PGVector with isolated candidate metadata
        long embedStart = System.currentTimeMillis();
        log.info("[EMBEDDING_STARTED] candidateProfileId={}, resumeDocId={}",
                savedProfile.getId(), savedProfile.getResumeDocumentId());
        try {
            resumeVectorService.storeResumeChunks(savedProfile.getId(), savedProfile.getResumeDocumentId(), rawText);
        } catch (Exception e) {
            log.warn("Vector storage skipped or non-blocking error: {}", e.getMessage());
        }
        long embedDuration = System.currentTimeMillis() - embedStart;
        stageTimings.put("embedding", embedDuration);
        log.info("[EMBEDDING_COMPLETED] duration={}ms", embedDuration);
        log.info("[PGVECTOR_SAVE_COMPLETED] duration={}ms", embedDuration);

        long totalDuration = System.currentTimeMillis() - uploadStartTime;
        log.info("[RESUME_PROCESSING_COMPLETED] totalDuration={}ms for candidate='{}' (file='{}')",
                totalDuration, savedProfile.getFullName(), originalFileName);

        return ResumeUploadResponseDto.builder()
                .resumeDocumentId(savedProfile.getResumeDocumentId())
                .originalFileName(originalFileName)
                .contentType(contentType)
                .fileSizeBytes(fileSizeBytes)
                .fileSha256(fileSha256)
                .extractedProfile(mapToDto(savedProfile))
                .stageTimingsMs(stageTimings)
                .totalDurationMs(totalDuration)
                .build();
    }

    @Transactional
    public CandidateProfile persistNewProfileAndDocument(CandidateProfileDto parsedDto,
                                                        String rawText, String originalFileName, String contentType,
                                                        long fileSizeBytes, String fileSha256, UUID userId) {
        CandidateProfile profile = new CandidateProfile();
        profile.setUserId(userId);
        profile.setFullName(parsedDto.getFullName() != null ? parsedDto.getFullName() : "Candidate");
        profile.setTargetRole(parsedDto.getTargetRole() != null ? parsedDto.getTargetRole() : "Software Engineer");

        try {
            profile.setEducationJson(objectMapper.writeValueAsString(parsedDto.getEducation()));
            profile.setSkillsJson(objectMapper.writeValueAsString(parsedDto.getSkills()));
            profile.setExperienceJson(objectMapper.writeValueAsString(parsedDto.getExperience()));
            profile.setProjectsJson(objectMapper.writeValueAsString(parsedDto.getProjects()));
            profile.setCertificationsJson(objectMapper.writeValueAsString(parsedDto.getCertifications()));
        } catch (Exception e) {
            log.error("Failed to serialize profile sections to JSON", e);
        }

        CandidateProfile savedProfile = profileRepository.save(profile);

        ResumeDocument doc = new ResumeDocument();
        doc.setCandidateProfileId(savedProfile.getId());
        doc.setOriginalFileName(originalFileName);
        doc.setContentType(contentType);
        doc.setFileSizeBytes(fileSizeBytes);
        doc.setFileSha256(fileSha256);
        doc.setExtractedText(rawText);
        doc.setStatus("PARSED_SUCCESS");
        ResumeDocument savedDoc = resumeDocumentRepository.save(doc);

        savedProfile.setResumeDocumentId(savedDoc.getId());
        return profileRepository.save(savedProfile);
    }

    @Transactional
    public CandidateProfile persistCandidateProfile(CandidateProfileDto dto, UUID userId) {
        CandidateProfile profile = new CandidateProfile();
        profile.setUserId(userId);
        profile.setFullName(dto.getFullName() != null ? dto.getFullName() : "Candidate");
        profile.setTargetRole(dto.getTargetRole() != null ? dto.getTargetRole() : "Software Engineer");
        profile.setResumeDocumentId(dto.getResumeDocumentId());

        try {
            profile.setEducationJson(objectMapper.writeValueAsString(dto.getEducation()));
            profile.setSkillsJson(objectMapper.writeValueAsString(dto.getSkills()));
            profile.setExperienceJson(objectMapper.writeValueAsString(dto.getExperience()));
            profile.setProjectsJson(objectMapper.writeValueAsString(dto.getProjects()));
            profile.setCertificationsJson(objectMapper.writeValueAsString(dto.getCertifications()));
        } catch (Exception e) {
            log.error("Failed to serialize profile sections to JSON", e);
        }

        return profileRepository.save(profile);
    }

    public CandidateProfileDto getProfileById(UUID profileId) {
        return profileRepository.findById(profileId)
                .map(this::mapToDto)
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found: " + profileId));
    }

    public CandidateProfileDto getProfileByResumeId(UUID resumeDocumentId) {
        ResumeDocument doc = resumeDocumentRepository.findById(resumeDocumentId)
                .orElseThrow(() -> new IllegalArgumentException("Resume document not found: " + resumeDocumentId));
        return getProfileById(doc.getCandidateProfileId());
    }

    public ResumeDocument getResumeDocument(UUID resumeDocumentId) {
        return resumeDocumentRepository.findById(resumeDocumentId)
                .orElseThrow(() -> new IllegalArgumentException("Resume document not found: " + resumeDocumentId));
    }

    public CandidateProfileDto getActiveProfile(UUID userId) {
        return getActiveProfile(userId, null);
    }

    public CandidateProfileDto getActiveProfile(UUID userId, UUID profileId) {
        if (profileId != null) {
            return profileRepository.findById(profileId)
                    .map(this::mapToDto)
                    .orElse(null);
        }
        if (userId != null) {
            return profileRepository.findByUserId(userId)
                    .map(this::mapToDto)
                    .orElse(null);
        }
        return null;
    }

    private String calculateSha256(MultipartFile file) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(file.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            log.warn("Failed to calculate SHA-256 hash: {}", e.getMessage());
            return "sha256-unavailable";
        }
    }

    @Transactional
    public CandidateProfileDto updateProfile(CandidateProfileDto updateDto, UUID userId) {
        CandidateProfile profile = null;
        if (updateDto.getId() != null) {
            profile = profileRepository.findById(updateDto.getId()).orElse(null);
        }
        if (profile == null && userId != null) {
            profile = profileRepository.findByUserId(userId).orElse(null);
        }
        if (profile == null) {
            profile = new CandidateProfile();
            if (userId != null) {
                profile.setUserId(userId);
            }
        }

        String name = updateDto.getFullName();
        if (name == null || name.trim().isEmpty()) {
            name = "Candidate";
        }
        profile.setFullName(name.trim());
        profile.setTargetRole(updateDto.getTargetRole());

        try {
            if (updateDto.getEducation() != null) {
                profile.setEducationJson(objectMapper.writeValueAsString(updateDto.getEducation()));
            }
            if (updateDto.getSkills() != null) {
                profile.setSkillsJson(objectMapper.writeValueAsString(updateDto.getSkills()));
            }
            if (updateDto.getExperience() != null) {
                profile.setExperienceJson(objectMapper.writeValueAsString(updateDto.getExperience()));
            }
            if (updateDto.getProjects() != null) {
                profile.setProjectsJson(objectMapper.writeValueAsString(updateDto.getProjects()));
            }
            if (updateDto.getCertifications() != null) {
                profile.setCertificationsJson(objectMapper.writeValueAsString(updateDto.getCertifications()));
            }
        } catch (Exception e) {
            log.error("Failed to serialize updated profile to JSON", e);
        }

        CandidateProfile saved = profileRepository.save(profile);
        return mapToDto(saved);
    }

    public CandidateProfileDto mapToDto(CandidateProfile entity) {
        if (entity == null) return null;

        CandidateProfileDto dto = new CandidateProfileDto();
        dto.setId(entity.getId());
        dto.setUserId(entity.getUserId());
        dto.setFullName(entity.getFullName());
        dto.setTargetRole(entity.getTargetRole());
        dto.setResumeDocumentId(entity.getResumeDocumentId());
        dto.setUpdatedAt(entity.getUpdatedAt() != null ? entity.getUpdatedAt() : Instant.now());

        try {
            if (entity.getEducationJson() != null) {
                dto.setEducation(objectMapper.readValue(entity.getEducationJson(), new TypeReference<List<CandidateProfileDto.EducationItemDto>>() {}));
            } else {
                dto.setEducation(new ArrayList<>());
            }
            if (entity.getSkillsJson() != null) {
                dto.setSkills(objectMapper.readValue(entity.getSkillsJson(), new TypeReference<List<CandidateProfileDto.CandidateSkillDto>>() {}));
            } else {
                dto.setSkills(new ArrayList<>());
            }
            if (entity.getExperienceJson() != null) {
                dto.setExperience(objectMapper.readValue(entity.getExperienceJson(), new TypeReference<List<CandidateProfileDto.ExperienceItemDto>>() {}));
            } else {
                dto.setExperience(new ArrayList<>());
            }
            if (entity.getProjectsJson() != null) {
                dto.setProjects(objectMapper.readValue(entity.getProjectsJson(), new TypeReference<List<CandidateProfileDto.ProjectItemDto>>() {}));
            } else {
                dto.setProjects(new ArrayList<>());
            }
            if (entity.getCertificationsJson() != null) {
                dto.setCertifications(objectMapper.readValue(entity.getCertificationsJson(), new TypeReference<List<String>>() {}));
            } else {
                dto.setCertifications(new ArrayList<>());
            }
        } catch (Exception e) {
            log.error("Failed to deserialize profile sections from JSON", e);
        }

        return dto;
    }
}
