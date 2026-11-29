package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.*;
import com.kmp.mephi.studsys.mapper.EntityDtoMapper;
import com.kmp.mephi.studsys.service.AssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
@RequiredArgsConstructor
public class AssignmentController {
    private final AssignmentService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDto create(@Valid @RequestBody CreateAssignmentRequest request) {
        return EntityDtoMapper.toDto(service.create(request.lessonId(), request.title(),
                request.description(), request.dueDate(), request.maxScore()));
    }

    @GetMapping("/{id}")
    public AssignmentDto get(@PathVariable Long id) { return EntityDtoMapper.toDto(service.get(id)); }

    @GetMapping("/lesson/{lessonId}")
    public List<AssignmentDto> byLesson(@PathVariable Long lessonId) {
        return service.getByLesson(lessonId).stream().map(EntityDtoMapper::toDto).toList();
    }

    @PutMapping("/{id}")
    public AssignmentDto update(@PathVariable Long id, @Valid @RequestBody UpdateAssignmentRequest request) {
        return EntityDtoMapper.toDto(service.update(id, request.title(), request.description(),
                request.dueDate(), request.maxScore()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }

    @PostMapping("/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionDto submit(@PathVariable Long id, @Valid @RequestBody SubmitAssignmentRequest request) {
        return EntityDtoMapper.toDto(service.submit(id, request.studentId(), request.content()));
    }

    @GetMapping("/{id}/submissions")
    public List<SubmissionDto> submissions(@PathVariable Long id) {
        return service.getByAssignment(id).stream().map(EntityDtoMapper::toDto).toList();
    }

    @GetMapping("/student/{studentId}/submissions")
    public List<SubmissionDto> studentSubmissions(@PathVariable Long studentId) {
        return service.getByStudent(studentId).stream().map(EntityDtoMapper::toDto).toList();
    }
}
