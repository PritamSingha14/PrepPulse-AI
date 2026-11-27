package com.prep.interview.controller;

import com.prep.interview.dto.request.CreateSessionRequestDto;
import com.prep.interview.dto.request.SubmitAnswerRequestDto;
import com.prep.interview.dto.response.*;
import com.prep.interview.service.InterviewSessionService;
import com.prep.interview.service.PdfReportGeneratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/api/interview-sessions", "/api/sessions"})
@Tag(name = "Interview Sessions", description = "Endpoints for creating and conducting AI interview sessions")
public class InterviewSessionController {

    private static final Logger log = LoggerFactory.getLogger(InterviewSessionController.class);

    private final InterviewSessionService sessionService;
    private final PdfReportGeneratorService pdfReportGeneratorService;

    public InterviewSessionController(InterviewSessionService sessionService,
                                    PdfReportGeneratorService pdfReportGeneratorService) {
        this.sessionService = sessionService;
        this.pdfReportGeneratorService = pdfReportGeneratorService;
    }

    @PostMapping
    @Operation(summary = "Create a new tailored interview session based on candidate resume")
    public ResponseEntity<SessionResponseDto> createSession(@Valid @RequestBody CreateSessionRequestDto request) {
        log.info("Received session creation request for role: {}, mode: {}, candidate: {}",
                request.getTargetRole(), request.getPracticeMode(), request.getCandidateProfileId());
        SessionResponseDto response = sessionService.createSession(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get interview session metadata")
    public ResponseEntity<SessionResponseDto> getSession(@PathVariable UUID id) {
        return ResponseEntity.ok(sessionService.getSession(id));
    }

    @GetMapping("/{id}/questions")
    @Operation(summary = "Get all questions for the session")
    public ResponseEntity<List<PublicQuestionDto>> getQuestions(@PathVariable UUID id) {
        return ResponseEntity.ok(sessionService.getQuestionsForSession(id));
    }

    @GetMapping("/{id}/current-question")
    @Operation(summary = "Get current active question for the session")
    public ResponseEntity<PublicQuestionDto> getCurrentQuestion(@PathVariable UUID id) {
        return ResponseEntity.ok(sessionService.getCurrentQuestion(id));
    }

    @PostMapping("/{id}/answers")
    @Operation(summary = "Submit answer for the current question and receive instant evaluation")
    public ResponseEntity<AnswerEvaluationResponseDto> submitAnswer(
            @PathVariable UUID id,
            @Valid @RequestBody SubmitAnswerRequestDto request) {
        return ResponseEntity.ok(sessionService.submitAnswer(id, request));
    }

    @PostMapping("/{id}/skip")
    @Operation(summary = "Skip a question and advance session progress")
    public ResponseEntity<SkipQuestionResponseDto> skipQuestion(
            @PathVariable UUID id,
            @Valid @RequestBody com.prep.interview.dto.request.SkipQuestionRequestDto request) {
        return ResponseEntity.ok(sessionService.skipQuestion(id, request));
    }

    @GetMapping("/{id}/results")
    @Operation(summary = "Get comprehensive interview session evaluation results")
    public ResponseEntity<SessionResultDto> getResults(@PathVariable UUID id) {
        return ResponseEntity.ok(sessionService.getSessionResult(id));
    }

    @GetMapping("/{id}/report/pdf")
    @Operation(summary = "Download comprehensive interview report PDF")
    public ResponseEntity<byte[]> downloadPdfReport(@PathVariable UUID id) {
        log.info("Client requested PDF interview report download for session: {}", id);
        byte[] pdfBytes = pdfReportGeneratorService.generateSessionReportPdf(id);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("PrepPulse_Interview_Report_" + id + ".pdf")
                .build());
        headers.setContentLength(pdfBytes.length);
        headers.setCacheControl(CacheControl.noCache().mustRevalidate());

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @GetMapping("/history")
    @Operation(summary = "Get recent interview sessions history")
    public ResponseEntity<List<SessionHistoryItemDto>> getHistory() {
        return ResponseEntity.ok(sessionService.getSessionHistory());
    }
}
