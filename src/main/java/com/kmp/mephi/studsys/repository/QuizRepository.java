package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    boolean existsByModule_Id(Long moduleId);
}
