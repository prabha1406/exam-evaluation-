package com.exam.exam_system2.service;

import com.exam.exam_system2.dto.QuestionRequest;
import com.exam.exam_system2.dto.QuestionResponse;
import com.exam.exam_system2.entity.Exam;
import com.exam.exam_system2.entity.Question;
import com.exam.exam_system2.repository.ExamRepository;
import com.exam.exam_system2.repository.QuestionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;

    public QuestionService(QuestionRepository questionRepository, ExamRepository examRepository) {
        this.questionRepository = questionRepository;
        this.examRepository = examRepository;
    }

    public QuestionResponse addQuestion(Long examId, QuestionRequest req) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new RuntimeException("Exam not found with id: " + examId));
        Question q = new Question();
        q.setExam(exam);
        mapRequestToEntity(req, q);
        return toResponse(questionRepository.save(q));
    }

    public List<QuestionResponse> getQuestionsByExam(Long examId) {
        return questionRepository.findByExamId(examId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public QuestionResponse updateQuestion(Long questionId, QuestionRequest req) {
        Question q = questionRepository.findById(questionId)
                .orElseThrow(() -> new RuntimeException("Question not found: " + questionId));
        mapRequestToEntity(req, q);
        return toResponse(questionRepository.save(q));
    }

    public void deleteQuestion(Long questionId) {
        questionRepository.deleteById(questionId);
    }

    private void mapRequestToEntity(QuestionRequest req, Question q) {
        q.setQuestionText(req.getQuestionText());
        q.setQuestionType(req.getQuestionType());
        q.setOptionA(req.getOptionA());
        q.setOptionB(req.getOptionB());
        q.setOptionC(req.getOptionC());
        q.setOptionD(req.getOptionD());
        q.setCorrectAnswer(req.getCorrectAnswer());
        q.setMarks(req.getMarks());
    }

    public QuestionResponse toResponse(Question q) {
        QuestionResponse r = new QuestionResponse();
        r.setId(q.getId());
        r.setQuestionText(q.getQuestionText());
        r.setQuestionType(q.getQuestionType());
        r.setOptionA(q.getOptionA());
        r.setOptionB(q.getOptionB());
        r.setOptionC(q.getOptionC());
        r.setOptionD(q.getOptionD());
        r.setMarks(q.getMarks());
        r.setExamId(q.getExam().getId());
        return r;
    }
}