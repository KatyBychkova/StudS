package com.kmp.mephi.studsys.dto;

import java.time.LocalDateTime;

public record QuizSubmissionDto(
        Long id,
        Long quizId,
        Long studentId,
        Integer score,
        LocalDateTime takenAt
) {}
