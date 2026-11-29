package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.QuizSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
    List<QuizSubmission> findByQuiz_IdOrderByTakenAtDesc(Long quizId);
    List<QuizSubmission> findByStudent_IdOrderByTakenAtDesc(Long studentId);
}
