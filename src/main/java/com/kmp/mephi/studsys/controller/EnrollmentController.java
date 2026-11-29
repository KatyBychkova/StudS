package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.EnrollRequest;
import com.kmp.mephi.studsys.dto.EnrollmentDto;
import com.kmp.mephi.studsys.mapper.EntityDtoMapper;
import com.kmp.mephi.studsys.service.EnrollmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {
    private final EnrollmentService enrollmentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDto enroll(@Valid @RequestBody EnrollRequest request) {
        return EntityDtoMapper.toDto(enrollmentService.enroll(request.userId(), request.courseId()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@RequestParam Long userId, @RequestParam Long courseId) {
        enrollmentService.unenroll(userId, courseId);
    }

    @GetMapping("/course/{courseId}")
    public List<EnrollmentDto> byCourse(@PathVariable Long courseId) {
        return enrollmentService.getCourseEnrollments(courseId).stream().map(EntityDtoMapper::toDto).toList();
    }

    @GetMapping("/student/{studentId}")
    public List<EnrollmentDto> byStudent(@PathVariable Long studentId) {
        return enrollmentService.getStudentEnrollments(studentId).stream().map(EntityDtoMapper::toDto).toList();
    }
}
