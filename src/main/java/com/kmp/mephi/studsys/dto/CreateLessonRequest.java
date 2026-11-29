package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateLessonRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10000) String content,
        @Size(max = 1000) String videoUrl
) {}
