package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.Map;
import java.util.Set;

public record QuizAttemptRequest(
        @NotNull @Positive Long studentId,
        @NotEmpty Map<@NotNull @Positive Long, @NotNull Set<@NotNull @Positive Long>> answers
) {}
