package com.kmp.mephi.studsys.dto;

import java.util.List;

public record ModuleDto(Long id, String title, int orderIndex, List<LessonDto> lessons, Long quizId) {}
