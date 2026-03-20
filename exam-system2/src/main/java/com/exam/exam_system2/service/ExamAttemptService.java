package com.exam.exam_system2.service;

import com.exam.exam_system2.dto.EvaluationResult;
import com.exam.exam_system2.dto.ExamSubmissionRequest;
import com.exam.exam_system2.dto.SubmitAnswerRequest;
import com.exam.exam_system2.entity.*;
import com.exam.exam_system2.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExamAttemptService {

    private final ExamAttemptRepository attemptRepository;
    private final StudentRepository studentRepository;
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final StudentAnswerRepository answerRepository;
    private final AiEvaluationService aiEvaluationService;

    public ExamAttemptService(ExamAttemptRepository attemptRepository,
                               StudentRepository studentRepository,
                               ExamRepository examRepository,
                               QuestionRepository questionRepository,
                               StudentAnswerRepository answerRepository,
                               AiEvaluationService aiEvaluationService) {
        this.attemptRepository = attemptRepository;
        this.studentRepository = studentRepository;
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.aiEvaluationService = aiEvaluationService;
    }

    @Transactional
    public Long startAttempt(Long studentId, Long examId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found: " + studentId));
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new RuntimeException("Exam not found: " + examId));

        attemptRepository.findByStudentIdAndExamIdAndStatus(
                studentId, examId, ExamAttempt.AttemptStatus.IN_PROGRESS)
                .ifPresent(a -> { throw new RuntimeException("An active attempt already exists."); });

        ExamAttempt attempt = new ExamAttempt();
        attempt.setStudent(student);
        attempt.setExam(exam);
        attempt.setStartedAt(LocalDateTime.now());
        attempt.setStatus(ExamAttempt.AttemptStatus.IN_PROGRESS);
        return attemptRepository.save(attempt).getId();
    }

    @Transactional
    public EvaluationResult submitAndEvaluate(Long attemptId, ExamSubmissionRequest submission) {
        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Attempt not found: " + attemptId));

        if (attempt.getStatus() != ExamAttempt.AttemptStatus.IN_PROGRESS) {
            throw new RuntimeException("Attempt is already submitted or evaluated.");
        }

        List<StudentAnswer> savedAnswers = new ArrayList<>();
        for (SubmitAnswerRequest ans : submission.getAnswers()) {
            Question question = questionRepository.findById(ans.getQuestionId())
                    .orElseThrow(() -> new RuntimeException("Question not found: " + ans.getQuestionId()));
            StudentAnswer sa = new StudentAnswer();
            sa.setExamAttempt(attempt);
            sa.setQuestion(question);
            sa.setAnswerText(ans.getAnswerText());
            savedAnswers.add(answerRepository.save(sa));
        }

        attempt.setSubmittedAt(LocalDateTime.now());
        attempt.setStatus(ExamAttempt.AttemptStatus.SUBMITTED);
        attemptRepository.save(attempt);

        for (StudentAnswer sa : savedAnswers) {
            aiEvaluationService.evaluate(sa);
            answerRepository.save(sa);
        }

        int totalScore = savedAnswers.stream()
                .mapToInt(sa -> sa.getMarksAwarded() != null ? sa.getMarksAwarded() : 0).sum();
        int maxScore = savedAnswers.stream()
                .mapToInt(sa -> sa.getQuestion().getMarks()).sum();
        boolean passed = totalScore >= attempt.getExam().getPassingMarks();

        String overallFeedback = aiEvaluationService.generateOverallFeedback(
                attempt.getStudent().getName(), attempt.getExam().getTitle(),
                totalScore, maxScore, attempt.getExam().getPassingMarks());

        attempt.setTotalScore(totalScore);
        attempt.setMaxScore(maxScore);
        attempt.setPassed(passed);
        attempt.setAiFeedback(overallFeedback);
        attempt.setStatus(ExamAttempt.AttemptStatus.EVALUATED);
        attemptRepository.save(attempt);

        return buildResult(attempt, savedAnswers, totalScore, maxScore, passed, overallFeedback);
    }

    public EvaluationResult getResult(Long attemptId) {
        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Attempt not found: " + attemptId));
        if (attempt.getStatus() == ExamAttempt.AttemptStatus.IN_PROGRESS) {
            throw new RuntimeException("Exam has not been submitted yet.");
        }
        List<StudentAnswer> answers = answerRepository.findByExamAttemptId(attemptId);
        return buildResult(attempt, answers,
                attempt.getTotalScore() != null ? attempt.getTotalScore() : 0,
                attempt.getMaxScore() != null ? attempt.getMaxScore() : 0,
                attempt.getPassed() != null && attempt.getPassed(),
                attempt.getAiFeedback());
    }

    public List<EvaluationResult> getStudentAttempts(Long studentId) {
        return attemptRepository.findByStudentId(studentId).stream()
                .filter(a -> a.getStatus() == ExamAttempt.AttemptStatus.EVALUATED)
                .map(a -> {
                    List<StudentAnswer> answers = answerRepository.findByExamAttemptId(a.getId());
                    return buildResult(a, answers,
                            a.getTotalScore() != null ? a.getTotalScore() : 0,
                            a.getMaxScore() != null ? a.getMaxScore() : 0,
                            a.getPassed() != null && a.getPassed(),
                            a.getAiFeedback());
                }).toList();
    }

    private EvaluationResult buildResult(ExamAttempt attempt, List<StudentAnswer> answers,
                                          int totalScore, int maxScore, boolean passed, String overallFeedback) {
        EvaluationResult result = new EvaluationResult();
        result.setAttemptId(attempt.getId());
        result.setStudentId(attempt.getStudent().getId());
        result.setStudentName(attempt.getStudent().getName());
        result.setExamId(attempt.getExam().getId());
        result.setExamTitle(attempt.getExam().getTitle());
        result.setTotalScore(totalScore);
        result.setMaxScore(maxScore);
        result.setPercentage(maxScore == 0 ? 0 : Math.round((double) totalScore / maxScore * 1000.0) / 10.0);
        result.setPassed(passed);
        result.setOverallFeedback(overallFeedback);

        List<EvaluationResult.AnswerEvaluation> evals = new ArrayList<>();
        for (StudentAnswer sa : answers) {
            EvaluationResult.AnswerEvaluation ae = new EvaluationResult.AnswerEvaluation();
            ae.setQuestionId(sa.getQuestion().getId());
            ae.setQuestionText(sa.getQuestion().getQuestionText());
            ae.setStudentAnswer(sa.getAnswerText());
            ae.setCorrectAnswer(sa.getQuestion().getCorrectAnswer());
            ae.setMarksAwarded(sa.getMarksAwarded() != null ? sa.getMarksAwarded() : 0);
            ae.setMaxMarks(sa.getQuestion().getMarks());
            ae.setCorrect(Boolean.TRUE.equals(sa.getIsCorrect()));
            ae.setFeedback(sa.getAiFeedback());
            evals.add(ae);
        }
        result.setAnswerEvaluations(evals);
        return result;
    }
}