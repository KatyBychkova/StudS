package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.AnswerOption;
import com.kmp.mephi.studsys.entity.Question;
import com.kmp.mephi.studsys.entity.QuestionType;
import com.kmp.mephi.studsys.entity.Quiz;
import com.kmp.mephi.studsys.error.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class QuizScoringService {

    public int calculateScore(Quiz quiz, Map<Long, Set<Long>> answers) {
        if (quiz.getQuestions().isEmpty()) {
            throw new BadRequestException("Quiz has no questions");
        }
        Set<Long> questionIds = quiz.getQuestions().stream().map(Question::getId).collect(Collectors.toSet());
        if (answers == null || !questionIds.containsAll(answers.keySet()) || answers.values().stream().anyMatch(java.util.Objects::isNull)) {
            throw new BadRequestException("Answers contain an unknown question or a null selection");
        }
        int correctQuestions = 0;
        for (Question question : quiz.getQuestions()) {
            Set<Long> selected = answers.getOrDefault(question.getId(), Set.of());
            Set<Long> available = question.getOptions().stream()
                    .map(AnswerOption::getId).collect(Collectors.toSet());
            if (!available.containsAll(selected)) {
                throw new BadRequestException("Selected option does not belong to question " + question.getId());
            }
            Set<Long> correct = question.getOptions().stream()
                    .filter(AnswerOption::isCorrect)
                    .map(AnswerOption::getId)
                    .collect(Collectors.toSet());
            if (correct.isEmpty()) {
                throw new BadRequestException("Question has no correct answer: " + question.getId());
            }
            if (question.getType() == QuestionType.SINGLE_CHOICE && correct.size() != 1) {
                throw new BadRequestException("Single-choice question must have exactly one correct option");
            }
            if (question.getType() == QuestionType.SINGLE_CHOICE && selected.size() > 1) {
                throw new BadRequestException("Single-choice question accepts only one answer: " + question.getId());
            }
            if (selected.equals(correct)) correctQuestions++;
        }
        return (int) Math.round(100.0 * correctQuestions / quiz.getQuestions().size());
    }
}
