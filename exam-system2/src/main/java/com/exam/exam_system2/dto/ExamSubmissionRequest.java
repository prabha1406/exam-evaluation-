package com.exam.exam_system2.dto;

import java.util.List;

public class ExamSubmissionRequest {
    private Long studentId;
    private List<SubmitAnswerRequest> answers;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public List<SubmitAnswerRequest> getAnswers() { return answers; }
    public void setAnswers(List<SubmitAnswerRequest> answers) { this.answers = answers; }
}