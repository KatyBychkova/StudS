package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.GradeSubmissionRequest;
import com.kmp.mephi.studsys.dto.SubmissionDto;
import com.kmp.mephi.studsys.mapper.EntityDtoMapper;
import com.kmp.mephi.studsys.service.AssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
public class SubmissionController {
    private final AssignmentService service;

    @GetMapping("/{id}")
    public SubmissionDto get(@PathVariable Long id) { return EntityDtoMapper.toDto(service.getSubmission(id)); }

    @PutMapping("/{id}/grade")
    public SubmissionDto grade(@PathVariable Long id, @Valid @RequestBody GradeSubmissionRequest request) {
        return EntityDtoMapper.toDto(service.grade(id, request.score(), request.feedback()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.deleteSubmission(id); }
}
