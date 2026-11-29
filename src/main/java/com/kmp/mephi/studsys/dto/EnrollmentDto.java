package com.kmp.mephi.studsys.dto;

import com.kmp.mephi.studsys.entity.EnrollmentStatus;
import java.time.LocalDateTime;

public record EnrollmentDto(
        Long id,
        Long studentId,
        Long courseId,
        LocalDateTime enrollDate,
        EnrollmentStatus status
) {}
