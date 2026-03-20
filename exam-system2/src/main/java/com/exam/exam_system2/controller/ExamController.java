package com.exam.exam_system2.controller;

import com.exam.exam_system2.dto.ExamRequest;
import com.exam.exam_system2.dto.ExamResponse;
import com.exam.exam_system2.service.ExamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
@CrossOrigin(origins = "*")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @PostMapping
    public ResponseEntity<ExamResponse> createExam(@RequestBody ExamRequest req) {
        return ResponseEntity.ok(examService.createExam(req));
    }

    @GetMapping
    public ResponseEntity<List<ExamResponse>> getAllExams() {
        return ResponseEntity.ok(examService.getAllExams());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExamResponse> getExam(@PathVariable Long id) {
        return ResponseEntity.ok(examService.getExamById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExamResponse> updateExam(@PathVariable Long id, @RequestBody ExamRequest req) {
        return ResponseEntity.ok(examService.updateExam(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteExam(@PathVariable Long id) {
        examService.deleteExam(id);
        return ResponseEntity.ok("Exam deleted successfully.");
    }

    @GetMapping("/search")
    public ResponseEntity<List<ExamResponse>> searchExams(@RequestParam String keyword) {
        return ResponseEntity.ok(examService.searchExams(keyword));
    }
}