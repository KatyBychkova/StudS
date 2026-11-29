package com.kmp.mephi.studsys.dto;

import java.util.List;

public record QuizDto(
        Long id,
        Long moduleId,
        String title,
        Integer timeLimitSeconds,
        List<QuestionDto> questions
) {}
