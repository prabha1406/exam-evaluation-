package com.exam.exam_system2.repository;

import com.exam.exam_system2.entity.StudentAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, Long> {
    List<StudentAnswer> findByExamAttemptId(Long attemptId);
}