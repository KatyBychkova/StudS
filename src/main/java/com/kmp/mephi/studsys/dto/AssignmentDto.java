package com.kmp.mephi.studsys.dto;

import java.time.LocalDateTime;

public record AssignmentDto(
        Long id,
        Long lessonId,
        String title,
        String description,
        LocalDateTime dueDate,
        Integer maxScore
) {}
