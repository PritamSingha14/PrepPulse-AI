package com.prep.interview.controller;

import com.prep.interview.dto.response.CandidateProfileDto;
import com.prep.interview.service.CandidateProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/candidate-profiles")
@Tag(name = "Candidate Profile", description = "Endpoints for managing candidate profile data")
public class CandidateProfileController {

    private final CandidateProfileService candidateProfileService;

    public CandidateProfileController(CandidateProfileService candidateProfileService) {
        this.candidateProfileService = candidateProfileService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get candidate profile by its unique profile ID")
    public ResponseEntity<CandidateProfileDto> getProfileById(@PathVariable UUID id) {
        CandidateProfileDto profile = candidateProfileService.getProfileById(id);
        return ResponseEntity.ok(profile);
    }

    @GetMapping("/me")
    @Operation(summary = "Get the active candidate profile")
    public ResponseEntity<CandidateProfileDto> getActiveProfile(
            @RequestParam(value = "userId", required = false) UUID userId,
            @RequestParam(value = "profileId", required = false) UUID profileId,
            @RequestHeader(value = "X-Profile-Id", required = false) UUID headerProfileId) {

        UUID targetProfileId = profileId != null ? profileId : headerProfileId;
        CandidateProfileDto profile = candidateProfileService.getActiveProfile(userId, targetProfileId);
        if (profile == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(profile);
    }

    @PutMapping("/me")
    @Operation(summary = "Update the active candidate profile")
    public ResponseEntity<CandidateProfileDto> updateProfile(
            @RequestBody CandidateProfileDto updateDto,
            @RequestParam(value = "userId", required = false) UUID userId) {

        CandidateProfileDto updated = candidateProfileService.updateProfile(updateDto, userId);
        return ResponseEntity.ok(updated);
    }
}
