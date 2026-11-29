package com.kmp.mephi.studsys.dto;

import com.kmp.mephi.studsys.entity.QuestionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateQuestionRequest(
        @NotBlank @Size(max = 2000) String text,
        @NotNull QuestionType type
) {}
