package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.ReviewDto;
import com.kmp.mephi.studsys.dto.ReviewRequest;
import com.kmp.mephi.studsys.mapper.EntityDtoMapper;
import com.kmp.mephi.studsys.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService service;

    @PostMapping("/api/courses/{courseId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto create(@PathVariable Long courseId, @Valid @RequestBody ReviewRequest request) {
        return EntityDtoMapper.toDto(service.create(
                courseId, request.studentId(), request.rating(), request.comment()));
    }

    @GetMapping("/api/courses/{courseId}/reviews")
    public List<ReviewDto> byCourse(@PathVariable Long courseId) {
        return service.getByCourse(courseId).stream().map(EntityDtoMapper::toDto).toList();
    }

    @GetMapping("/api/reviews/{id}")
    public ReviewDto get(@PathVariable Long id) { return EntityDtoMapper.toDto(service.get(id)); }

    @PutMapping("/api/reviews/{id}")
    public ReviewDto update(@PathVariable Long id, @Valid @RequestBody com.kmp.mephi.studsys.dto.UpdateReviewRequest request) {
        return EntityDtoMapper.toDto(service.update(id, request.rating(), request.comment()));
    }

    @DeleteMapping("/api/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long reviewId) { service.delete(reviewId); }
}
