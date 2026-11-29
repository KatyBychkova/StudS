package com.kmp.mephi.studsys.dto;

import java.time.LocalDateTime;

public record ReviewDto(
        Long id,
        Long courseId,
        Long studentId,
        int rating,
        String comment,
        LocalDateTime createdAt
) {}
