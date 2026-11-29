package com.kmp.mephi.studsys.mapper;

import com.kmp.mephi.studsys.dto.CourseDto;
import com.kmp.mephi.studsys.dto.LessonDto;
import com.kmp.mephi.studsys.dto.ModuleDto;
import com.kmp.mephi.studsys.entity.Course;
import com.kmp.mephi.studsys.entity.Lesson;
import com.kmp.mephi.studsys.entity.ModuleEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CourseMapper {
    @Mapping(target = "teacherId", source = "teacher.id")
    @Mapping(target = "category", source = "category.name")
    @Mapping(target = "modules", source = "modules")
    CourseDto toDto(Course course);

    @Mapping(target = "teacherId", source = "teacher.id")
    @Mapping(target = "category", source = "category.name")
    @Mapping(target = "modules", ignore = true)
    CourseDto toSummaryDto(Course course);

    com.kmp.mephi.studsys.dto.CatalogDto toDto(com.kmp.mephi.studsys.entity.Tag tag);

    @Mapping(target = "quizId", source = "quiz.id")
    ModuleDto toDto(ModuleEntity module);
    LessonDto toDto(Lesson lesson);
}
