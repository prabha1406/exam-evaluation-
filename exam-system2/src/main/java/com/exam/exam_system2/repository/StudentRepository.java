package com.exam.exam_system2.repository;

import com.exam.exam_system2.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {
}