package com.kmp.mephi.studsys.dto;

import java.time.LocalDateTime;

public record SubmissionDto(
        Long id,
        Long assignmentId,
        Long studentId,
        LocalDateTime submittedAt,
        String content,
        Integer score,
        String feedback
) {}
