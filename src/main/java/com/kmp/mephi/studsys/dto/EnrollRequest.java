package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollRequest(
        @NotNull @Positive Long userId,
        @NotNull @Positive Long courseId
) {}
