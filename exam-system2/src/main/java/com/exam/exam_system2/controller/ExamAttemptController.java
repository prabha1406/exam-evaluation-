package com.exam.exam_system2.controller;

import com.exam.exam_system2.dto.EvaluationResult;
import com.exam.exam_system2.dto.ExamSubmissionRequest;
import com.exam.exam_system2.service.ExamAttemptService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ExamAttemptController {

    private final ExamAttemptService attemptService;

    public ExamAttemptController(ExamAttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping("/students/{studentId}/exams/{examId}/start")
    public ResponseEntity<Map<String, Object>> startAttempt(
            @PathVariable Long studentId, @PathVariable Long examId) {
        Long attemptId = attemptService.startAttempt(studentId, examId);
        return ResponseEntity.ok(Map.of(
                "attemptId", attemptId,
                "message", "Exam started. Submit answers to /api/attempts/" + attemptId + "/submit"
        ));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public ResponseEntity<EvaluationResult> submitExam(
            @PathVariable Long attemptId, @RequestBody ExamSubmissionRequest submission) {
        return ResponseEntity.ok(attemptService.submitAndEvaluate(attemptId, submission));
    }

    @GetMapping("/attempts/{attemptId}/result")
    public ResponseEntity<EvaluationResult> getResult(@PathVariable Long attemptId) {
        return ResponseEntity.ok(attemptService.getResult(attemptId));
    }

    @GetMapping("/students/{studentId}/results")
    public ResponseEntity<List<EvaluationResult>> getStudentResults(@PathVariable Long studentId) {
        return ResponseEntity.ok(attemptService.getStudentAttempts(studentId));
    }
}