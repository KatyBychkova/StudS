package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateModuleRequest(
        @NotBlank @Size(max = 200) String title,
        @Min(0) int orderIndex
) {}
