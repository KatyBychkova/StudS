package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAnswerOptionRequest(
        @NotBlank @Size(max = 1000) String text,
        boolean correct
) {}
