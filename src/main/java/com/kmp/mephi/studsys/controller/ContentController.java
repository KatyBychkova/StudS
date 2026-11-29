package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.CreateLessonRequest;
import com.kmp.mephi.studsys.dto.CreateModuleRequest;
import com.kmp.mephi.studsys.dto.LessonDto;
import com.kmp.mephi.studsys.dto.ModuleDto;
import com.kmp.mephi.studsys.mapper.CourseMapper;
import com.kmp.mephi.studsys.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {
    private final CourseService courseService;
    private final CourseMapper mapper;

    @GetMapping("/modules/{id}")
    public ModuleDto getModule(@PathVariable Long id) { return mapper.toDto(courseService.getModule(id)); }

    @PutMapping("/modules/{id}")
    public ModuleDto updateModule(@PathVariable Long id, @Valid @RequestBody CreateModuleRequest request) {
        return mapper.toDto(courseService.updateModule(id, request.title(), request.orderIndex()));
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long id) { courseService.deleteModule(id); }

    @PostMapping("/modules/{moduleId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonDto addLesson(@PathVariable Long moduleId, @Valid @RequestBody CreateLessonRequest request) {
        return mapper.toDto(courseService.addLesson(
                moduleId, request.title(), request.content(), request.videoUrl()));
    }

    @GetMapping("/lessons/{id}")
    public LessonDto getLesson(@PathVariable Long id) { return mapper.toDto(courseService.getLesson(id)); }

    @PutMapping("/lessons/{id}")
    public LessonDto updateLesson(@PathVariable Long id, @Valid @RequestBody CreateLessonRequest request) {
        return mapper.toDto(courseService.updateLesson(id, request.title(), request.content(), request.videoUrl()));
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable Long id) { courseService.deleteLesson(id); }
}
