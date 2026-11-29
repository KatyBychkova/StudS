package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.*;
import com.kmp.mephi.studsys.mapper.CourseMapper;
import com.kmp.mephi.studsys.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;
    private final CourseMapper courseMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDto create(@Valid @RequestBody CreateCourseRequest request) {
        return courseMapper.toSummaryDto(courseService.createCourse(
                request.title(), request.description(), request.categoryId(), request.teacherId()));
    }

    @GetMapping("/{id}")
    public CourseDto get(@PathVariable Long id) {
        return courseMapper.toDto(courseService.getCourseGraph(id));
    }

    @GetMapping
    public List<CourseDto> getAll(@RequestParam(required = false) String category) {
        return courseService.getCourses(category).stream().map(courseMapper::toSummaryDto).toList();
    }

    @PutMapping("/{id}")
    public CourseDto update(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest request) {
        return courseMapper.toSummaryDto(courseService.updateCourse(
                id, request.title(), request.description(), request.categoryId(), request.teacherId()));
    }

    @PutMapping("/{id}/tags")
    public List<CatalogDto> replaceTags(@PathVariable Long id, @Valid @RequestBody CourseTagsRequest request) {
        return courseService.replaceTags(id, request.tagIds()).getTags().stream()
                .map(tag -> new CatalogDto(tag.getId(), tag.getName())).toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        courseService.deleteCourse(id);
    }

    @PostMapping("/{courseId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleDto addModule(@PathVariable Long courseId, @Valid @RequestBody CreateModuleRequest request) {
        return courseMapper.toDto(courseService.addModule(courseId, request.title(), request.orderIndex()));
    }
}
