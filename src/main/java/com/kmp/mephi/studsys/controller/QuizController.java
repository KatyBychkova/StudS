package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.*;
import com.kmp.mephi.studsys.mapper.EntityDtoMapper;
import com.kmp.mephi.studsys.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class QuizController {
    private final QuizService service;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizDto create(@Valid @RequestBody CreateQuizRequest request) {
        return EntityDtoMapper.toDto(service.create(
                request.moduleId(), request.title(), request.timeLimitSeconds()));
    }

    @GetMapping("/{id}")
    public QuizDto get(@PathVariable Long id) {
        var quiz = service.get(id);
        return access.isStaff() ? EntityDtoMapper.toDto(quiz) : EntityDtoMapper.toStudentDto(quiz);
    }

    @PutMapping("/{id}")
    public QuizDto update(@PathVariable Long id, @Valid @RequestBody UpdateQuizRequest request) {
        return EntityDtoMapper.toDto(service.update(id, request.title(), request.timeLimitSeconds()));
    }

    @GetMapping("/questions/{id}")
    public QuestionDto getQuestion(@PathVariable Long id) { return EntityDtoMapper.toDto(service.getQuestion(id)); }

    @PutMapping("/questions/{id}")
    public QuestionDto updateQuestion(@PathVariable Long id, @Valid @RequestBody CreateQuestionRequest request) {
        return EntityDtoMapper.toDto(service.updateQuestion(id, request.text(), request.type()));
    }

    @DeleteMapping("/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@PathVariable Long id) { service.deleteQuestion(id); }

    @GetMapping("/options/{id}")
    public AnswerOptionDto getOption(@PathVariable Long id) { return EntityDtoMapper.toDto(service.getOption(id)); }

    @PutMapping("/options/{id}")
    public AnswerOptionDto updateOption(@PathVariable Long id, @Valid @RequestBody CreateAnswerOptionRequest request) {
        return EntityDtoMapper.toDto(service.updateOption(id, request.text(), request.correct()));
    }

    @DeleteMapping("/options/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOption(@PathVariable Long id) { service.deleteOption(id); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }

    @PostMapping("/{quizId}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionDto addQuestion(@PathVariable Long quizId, @Valid @RequestBody CreateQuestionRequest request) {
        return EntityDtoMapper.toDto(service.addQuestion(quizId, request.text(), request.type()));
    }

    @PostMapping("/questions/{questionId}/options")
    @ResponseStatus(HttpStatus.CREATED)
    public AnswerOptionDto addOption(@PathVariable Long questionId,
                                     @Valid @RequestBody CreateAnswerOptionRequest request) {
        return EntityDtoMapper.toDto(service.addOption(questionId, request.text(), request.correct()));
    }

    @PostMapping("/{quizId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizSubmissionDto takeQuiz(@PathVariable Long quizId, @Valid @RequestBody QuizAttemptRequest request) {
        return EntityDtoMapper.toDto(service.evaluateAndSubmit(quizId, request.studentId(), request.answers()));
    }

    @GetMapping("/{quizId}/results")
    public List<QuizSubmissionDto> resultsByQuiz(@PathVariable Long quizId) {
        return service.getResultsByQuiz(quizId).stream().map(EntityDtoMapper::toDto).toList();
    }

    @GetMapping("/student/{studentId}/results")
    public List<QuizSubmissionDto> resultsByStudent(@PathVariable Long studentId) {
        return service.getResultsByStudent(studentId).stream().map(EntityDtoMapper::toDto).toList();
    }
}
