package com.exam.exam_system2.service;

import com.exam.exam_system2.entity.Question;
import com.exam.exam_system2.entity.StudentAnswer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class AiEvaluationService {

    private static final Logger log = LoggerFactory.getLogger(AiEvaluationService.class);

    @Value("${python.ai.service.url:http://localhost:8000}")
    private String pythonServiceUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ── Main evaluate method ──────────────────────────────────────────────────
    public void evaluate(StudentAnswer studentAnswer) {
        Question question = studentAnswer.getQuestion();
        String studentAns = studentAnswer.getAnswerText();

        if (studentAns == null || studentAns.isBlank()) {
            studentAnswer.setMarksAwarded(0);
            studentAnswer.setIsCorrect(false);
            studentAnswer.setAiFeedback("No answer provided.");
            return;
        }

        try {
            // Build request body for Python service
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("question_text", question.getQuestionText());
            requestBody.put("question_type", question.getQuestionType().toString());
            requestBody.put("correct_answer",
                    question.getCorrectAnswer() != null ? question.getCorrectAnswer() : "");
            requestBody.put("student_answer", studentAns);
            requestBody.put("max_marks", question.getMarks());

            // Call Python AI service
            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(pythonServiceUrl + "/evaluate/single"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                // Parse Python response
                JsonNode result = objectMapper.readTree(response.body());
                int marks = result.path("marks_awarded").asInt(0);
                boolean isCorrect = result.path("is_correct").asBoolean(false);
                String feedback = result.path("feedback").asText("No feedback.");

                studentAnswer.setMarksAwarded(marks);
                studentAnswer.setIsCorrect(isCorrect);
                studentAnswer.setAiFeedback(feedback);

                log.info("AI evaluated answer — marks: {}/{}, correct: {}",
                        marks, question.getMarks(), isCorrect);
            } else {
                log.error("Python service returned: {}", response.statusCode());
                fallbackEvaluate(studentAnswer, question, studentAns);
            }

        } catch (Exception e) {
            log.error("Failed to call Python AI service: {}", e.getMessage());
            fallbackEvaluate(studentAnswer, question, studentAns);
        }
    }

    // ── Overall feedback ─────────────────────────────────────────────────────
    public String generateOverallFeedback(String studentName, String examTitle,
                                           int score, int maxScore, int passingMarks) {
        double pct = maxScore == 0 ? 0 : (double) score / maxScore * 100;
        boolean passed = score >= passingMarks;

        try {
            // We reuse the bulk endpoint's overall feedback
            // For now generate a simple summary
            String result = passed ? "PASSED ✓" : "FAILED ✗";
            return String.format(
                    "%s scored %d/%d (%.1f%%) on '%s' — %s",
                    studentName, score, maxScore, pct, examTitle, result
            );
        } catch (Exception e) {
            return String.format("%s scored %d/%d (%.1f%%) — %s",
                    studentName, score, maxScore, pct, passed ? "PASSED ✓" : "FAILED ✗");
        }
    }

    // ── Fallback if Python service is down ───────────────────────────────────
    private void fallbackEvaluate(StudentAnswer sa, Question q, String studentAns) {
        log.warn("Using fallback heuristic evaluation for question: {}", q.getId());

        if (q.getQuestionType().toString().equals("MCQ")) {
            boolean correct = q.getCorrectAnswer() != null &&
                    q.getCorrectAnswer().trim().equalsIgnoreCase(studentAns.trim());
            sa.setMarksAwarded(correct ? q.getMarks() : 0);
            sa.setIsCorrect(correct);
            sa.setAiFeedback(correct ? "Correct!" :
                    "Incorrect. Correct answer: " + q.getCorrectAnswer());
            return;
        }

        if (q.getCorrectAnswer() == null || q.getCorrectAnswer().isBlank()) {
            sa.setMarksAwarded(q.getMarks() / 2);
            sa.setIsCorrect(null);
            sa.setAiFeedback("Answer recorded. Manual grading required.");
            return;
        }

        String[] modelWords = q.getCorrectAnswer().toLowerCase().split("\\W+");
        String studentLower = studentAns.toLowerCase();
        long matched = java.util.Arrays.stream(modelWords)
                .filter(w -> w.length() > 3)
                .filter(studentLower::contains)
                .count();
        long total = java.util.Arrays.stream(modelWords)
                .filter(w -> w.length() > 3).count();
        double ratio = total == 0 ? 0 : (double) matched / total;
        int awarded = (int) Math.round(ratio * q.getMarks());

        sa.setMarksAwarded(awarded);
        sa.setIsCorrect(ratio >= 0.7);
        sa.setAiFeedback(String.format("%.0f%% keyword match. %s",
                ratio * 100,
                ratio >= 0.7 ? "Good answer." : "Review the model answer."));
    }
}