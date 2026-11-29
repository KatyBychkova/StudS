package com.kmp.mephi.studsys.dto;

import com.kmp.mephi.studsys.entity.QuestionType;
import java.util.List;

public record QuestionDto(Long id, String text, QuestionType type, List<AnswerOptionDto> options) {}
