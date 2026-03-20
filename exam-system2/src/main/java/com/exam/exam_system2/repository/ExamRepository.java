package com.exam.exam_system2.repository;

import com.exam.exam_system2.entity.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findBySubject(String subject);
    List<Exam> findByTitleContainingIgnoreCase(String keyword);
}