package com.prep.interview.controller;

import com.prep.interview.dto.response.CandidateProfileDto;
import com.prep.interview.dto.response.ResumeUploadResponseDto;
import com.prep.interview.entity.ResumeDocument;
import com.prep.interview.service.CandidateProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/resumes")
@Tag(name = "Resume Extraction", description = "Endpoints for uploading resumes and extracting candidate profiles")
public class ResumeController {

    private static final Logger log = LoggerFactory.getLogger(ResumeController.class);

    private final CandidateProfileService candidateProfileService;

    public ResumeController(CandidateProfileService candidateProfileService) {
        this.candidateProfileService = candidateProfileService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and extract candidate resume into a structured profile")
    public ResponseEntity<ResumeUploadResponseDto> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "userId", required = false) UUID userId) {

        log.info("Received resume upload: {} ({} bytes)", file.getOriginalFilename(), file.getSize());

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        ResumeUploadResponseDto response = candidateProfileService.uploadAndExtract(file, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get resume document by its unique resume ID")
    public ResponseEntity<ResumeDocument> getResumeDocument(@PathVariable UUID id) {
        ResumeDocument doc = candidateProfileService.getResumeDocument(id);
        return ResponseEntity.ok(doc);
    }

    @GetMapping("/{id}/profile")
    @Operation(summary = "Get candidate profile associated with a specific resume ID")
    public ResponseEntity<CandidateProfileDto> getProfileByResumeId(@PathVariable UUID id) {
        CandidateProfileDto profile = candidateProfileService.getProfileByResumeId(id);
        return ResponseEntity.ok(profile);
    }
}
