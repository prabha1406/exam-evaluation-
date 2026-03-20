package com.exam.exam_system2.controller;

import com.exam.exam_system2.dto.QuestionRequest;
import com.exam.exam_system2.dto.QuestionResponse;
import com.exam.exam_system2.service.QuestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams/{examId}/questions")
@CrossOrigin(origins = "*")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public ResponseEntity<QuestionResponse> addQuestion(
            @PathVariable Long examId, @RequestBody QuestionRequest req) {
        return ResponseEntity.ok(questionService.addQuestion(examId, req));
    }

    @GetMapping
    public ResponseEntity<List<QuestionResponse>> getQuestions(@PathVariable Long examId) {
        return ResponseEntity.ok(questionService.getQuestionsByExam(examId));
    }

    @PutMapping("/{questionId}")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable Long examId,
            @PathVariable Long questionId,
            @RequestBody QuestionRequest req) {
        return ResponseEntity.ok(questionService.updateQuestion(questionId, req));
    }

    @DeleteMapping("/{questionId}")
    public ResponseEntity<String> deleteQuestion(
            @PathVariable Long examId, @PathVariable Long questionId) {
        questionService.deleteQuestion(questionId);
        return ResponseEntity.ok("Question deleted.");
    }
}