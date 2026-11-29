package com.kmp.mephi.studsys.mapper;

import com.kmp.mephi.studsys.dto.*;
import com.kmp.mephi.studsys.entity.*;

public final class EntityDtoMapper {
    private EntityDtoMapper() {}

    public static EnrollmentDto toDto(Enrollment value) {
        return new EnrollmentDto(value.getId(), value.getStudent().getId(), value.getCourse().getId(),
                value.getEnrollDate(), value.getStatus());
    }

    public static AssignmentDto toDto(Assignment value) {
        return new AssignmentDto(value.getId(), value.getLesson().getId(), value.getTitle(),
                value.getDescription(), value.getDueDate(), value.getMaxScore());
    }

    public static SubmissionDto toDto(Submission value) {
        return new SubmissionDto(value.getId(), value.getAssignment().getId(), value.getStudent().getId(),
                value.getSubmittedAt(), value.getContent(), value.getScore(), value.getFeedback());
    }

    public static QuizDto toDto(Quiz value) {
        return new QuizDto(value.getId(), value.getModule().getId(), value.getTitle(),
                value.getTimeLimitSeconds(), value.getQuestions().stream().map(EntityDtoMapper::toDto).toList());
    }

    public static QuestionDto toDto(Question value) {
        return new QuestionDto(value.getId(), value.getText(), value.getType(),
                value.getOptions().stream().map(EntityDtoMapper::toDto).toList());
    }

    public static AnswerOptionDto toDto(AnswerOption value) {
        return new AnswerOptionDto(value.getId(), value.getText(), value.isCorrect());
    }

    public static QuizDto toStudentDto(Quiz value) {
        return new QuizDto(value.getId(), value.getModule().getId(), value.getTitle(), value.getTimeLimitSeconds(),
                value.getQuestions().stream().map(q -> new QuestionDto(q.getId(), q.getText(), q.getType(),
                        q.getOptions().stream().map(o -> new AnswerOptionDto(o.getId(), o.getText(), null)).toList())).toList());
    }

    public static QuizSubmissionDto toDto(QuizSubmission value) {
        return new QuizSubmissionDto(value.getId(), value.getQuiz().getId(), value.getStudent().getId(),
                value.getScore(), value.getTakenAt());
    }

    public static ProfileDto toDto(Profile value) {
        return new ProfileDto(value.getId(), value.getUser().getId(), value.getBio(), value.getAvatarUrl());
    }

    public static ReviewDto toDto(CourseReview value) {
        return new ReviewDto(value.getId(), value.getCourse().getId(), value.getStudent().getId(),
                value.getRating(), value.getComment(), value.getCreatedAtReview());
    }
}
