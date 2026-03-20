package com.exam.exam_system2.service;

import com.exam.exam_system2.dto.ExamRequest;
import com.exam.exam_system2.dto.ExamResponse;
import com.exam.exam_system2.entity.Exam;
import com.exam.exam_system2.repository.ExamRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExamService {

    private final ExamRepository examRepository;

    public ExamService(ExamRepository examRepository) {
        this.examRepository = examRepository;
    }

    public ExamResponse createExam(ExamRequest req) {
        Exam exam = new Exam(
                req.getTitle(),
                req.getDescription(),
                req.getSubject(),
                req.getDurationMinutes(),
                req.getTotalMarks(),
                req.getPassingMarks()
        );
        return toResponse(examRepository.save(exam));
    }

    public List<ExamResponse> getAllExams() {
        return examRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ExamResponse getExamById(Long id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exam not found with id: " + id));
        return toResponse(exam);
    }

    public ExamResponse updateExam(Long id, ExamRequest req) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exam not found with id: " + id));
        exam.setTitle(req.getTitle());
        exam.setDescription(req.getDescription());
        exam.setSubject(req.getSubject());
        exam.setDurationMinutes(req.getDurationMinutes());
        exam.setTotalMarks(req.getTotalMarks());
        exam.setPassingMarks(req.getPassingMarks());
        return toResponse(examRepository.save(exam));
    }

    public void deleteExam(Long id) {
        examRepository.deleteById(id);
    }

    public List<ExamResponse> searchExams(String keyword) {
        return examRepository.findByTitleContainingIgnoreCase(keyword).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ExamResponse toResponse(Exam exam) {
        ExamResponse r = new ExamResponse();
        r.setId(exam.getId());
        r.setTitle(exam.getTitle());
        r.setDescription(exam.getDescription());
        r.setSubject(exam.getSubject());
        r.setDurationMinutes(exam.getDurationMinutes());
        r.setTotalMarks(exam.getTotalMarks());
        r.setPassingMarks(exam.getPassingMarks());
        r.setCreatedAt(exam.getCreatedAt());
        r.setQuestionCount(exam.getQuestions() != null ? exam.getQuestions().size() : 0);
        return r;
    }
}