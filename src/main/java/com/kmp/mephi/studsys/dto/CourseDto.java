package com.kmp.mephi.studsys.dto;

import java.util.List;

public record CourseDto(
        Long id,
        String title,
        String description,
        String category,
        Long teacherId,
        List<ModuleDto> modules,
        List<CatalogDto> tags
) {}
