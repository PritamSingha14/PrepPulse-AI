package com.prep.interview.controller;

import com.prep.interview.service.AudioTranscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/audio")
@Tag(name = "Audio Transcription", description = "Endpoints for converting spoken audio to transcript using Gemini AI")
public class AudioTranscriptionController {

    private final AudioTranscriptionService audioTranscriptionService;

    public AudioTranscriptionController(AudioTranscriptionService audioTranscriptionService) {
        this.audioTranscriptionService = audioTranscriptionService;
    }

    @PostMapping(value = "/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Transcribe recorded voice audio to plain text with contextual domain biasing")
    public ResponseEntity<Map<String, Object>> transcribeAudio(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "technicalContext", required = false) String technicalContext,
            @RequestParam(value = "candidateSkills", required = false) String candidateSkills,
            @RequestParam(value = "questionContext", required = false) String questionContext) {

        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Uploaded audio file was empty",
                    "transcript", ""
            ));
        }

        try {
            byte[] bytes = file.getBytes();
            String mimeType = file.getContentType();
            String transcript = audioTranscriptionService.transcribeAudio(
                    bytes, mimeType, technicalContext, candidateSkills, questionContext);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "transcript", transcript,
                    "bytesReceived", bytes.length,
                    "mimeType", mimeType != null ? mimeType : "audio/webm"
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage() != null ? e.getMessage() : "Failed to transcribe audio",
                    "transcript", ""
            ));
        }
    }
}
