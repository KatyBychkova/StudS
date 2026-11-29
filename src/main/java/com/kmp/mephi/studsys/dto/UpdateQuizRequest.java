package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateQuizRequest(@NotBlank @Size(max = 200) String title,
                                @Positive Integer timeLimitSeconds) {}
