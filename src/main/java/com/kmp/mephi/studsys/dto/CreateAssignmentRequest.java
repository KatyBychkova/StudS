package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record CreateAssignmentRequest(
        @NotNull @Positive Long lessonId,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 5000) String description,
        @Future LocalDateTime dueDate,
        @NotNull @Positive Integer maxScore
) {}
