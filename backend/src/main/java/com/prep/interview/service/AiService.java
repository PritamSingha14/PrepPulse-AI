package com.prep.interview.service;

import com.prep.interview.dto.response.AnswerEvaluationResponseDto;
import com.prep.interview.dto.response.CandidateProfileDto;
import com.prep.interview.entity.InterviewQuestion;
import com.prep.interview.entity.InterviewSession;

import java.util.List;

public interface AiService {

    String generateText(String systemPrompt, String userPrompt);

    String generateJson(String systemPrompt, String userPrompt);

    AnswerEvaluationResponseDto.AnswerFeedbackDto evaluateAnswer(
            String questionText,
            String candidateAnswer,
            String expectedAnswer,
            String questionType);

    List<InterviewQuestion> generateInterviewQuestions(
            InterviewSession session,
            CandidateProfileDto profile,
            int count,
            List<String> vectorContext);

    default List<InterviewQuestion> generateInterviewQuestions(
            InterviewSession session,
            CandidateProfileDto profile,
            int count) {
        return generateInterviewQuestions(session, profile, count, java.util.Collections.emptyList());
    }

    String getActiveProviderName();
}
