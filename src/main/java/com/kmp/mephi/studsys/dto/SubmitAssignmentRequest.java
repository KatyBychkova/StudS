package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SubmitAssignmentRequest(
        @NotNull @Positive Long studentId,
        @NotBlank @Size(max = 10000) String content
) {}
