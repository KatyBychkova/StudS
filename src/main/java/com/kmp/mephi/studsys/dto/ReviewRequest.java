package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotNull @Positive Long studentId,
        @Min(1) @Max(5) int rating,
        @Size(max = 2000) String comment
) {}
