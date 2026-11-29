package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.error.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuizScoringServiceTest {
    private final QuizScoringService service = new QuizScoringService();

    @Test
    void allCorrectAnswersScoreOneHundred() {
        Question question = question(1L, QuestionType.SINGLE_CHOICE, 10L, true);
        assertThat(service.calculateScore(quiz(question), Map.of(1L, Set.of(10L)))).isEqualTo(100);
    }

    @Test
    void partialAnswersProduceProportionalScore() {
        Question first = question(1L, QuestionType.SINGLE_CHOICE, 10L, true);
        Question second = question(2L, QuestionType.SINGLE_CHOICE, 20L, true);
        second.getOptions().add(option(21L, second, false));
        assertThat(service.calculateScore(quiz(first, second), Map.of(1L, Set.of(10L), 2L, Set.of(21L))))
                .isEqualTo(50);
    }

    @Test
    void multipleChoiceRequiresExactSet() {
        Question question = question(1L, QuestionType.MULTIPLE_CHOICE, 10L, true);
        AnswerOption secondCorrect = option(11L, question, true);
        question.getOptions().add(secondCorrect);

        assertThat(service.calculateScore(quiz(question), Map.of(1L, Set.of(10L)))).isZero();
        assertThat(service.calculateScore(quiz(question), Map.of(1L, Set.of(10L, 11L)))).isEqualTo(100);
    }

    @Test
    void foreignOptionIsRejected() {
        Question question = question(1L, QuestionType.SINGLE_CHOICE, 10L, true);
        assertThatThrownBy(() -> service.calculateScore(quiz(question), Map.of(1L, Set.of(999L))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void singleChoiceRejectsSeveralSelectedOptions() {
        Question question = question(1L, QuestionType.SINGLE_CHOICE, 10L, true);
        question.getOptions().add(option(11L, question, false));
        assertThatThrownBy(() -> service.calculateScore(quiz(question), Map.of(1L, Set.of(10L, 11L))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void foreignQuestionIsRejected() {
        assertThatThrownBy(() -> service.calculateScore(quiz(question(1L, QuestionType.SINGLE_CHOICE, 10L, true)), Map.of(999L, Set.of(10L))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void nullSelectionIsRejected() {
        Map<Long, Set<Long>> answers = new java.util.HashMap<>();
        answers.put(1L, null);
        assertThatThrownBy(() -> service.calculateScore(quiz(question(1L, QuestionType.SINGLE_CHOICE, 10L, true)), answers))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void emptyQuizIsRejected() {
        assertThatThrownBy(() -> service.calculateScore(quiz(), Map.of())).isInstanceOf(BadRequestException.class);
    }

    @Test
    void missingCorrectAnswerIsRejected() {
        assertThatThrownBy(() -> service.calculateScore(quiz(question(1L, QuestionType.SINGLE_CHOICE, 10L, false)), Map.of()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void unansweredQuestionScoresZero() {
        assertThat(service.calculateScore(quiz(question(1L, QuestionType.SINGLE_CHOICE, 10L, true)), Map.of())).isZero();
    }

    private Quiz quiz(Question... questions) {
        Quiz quiz = Quiz.builder().questions(new ArrayList<>()).build();
        quiz.getQuestions().addAll(List.of(questions));
        return quiz;
    }

    private Question question(Long id, QuestionType type, Long optionId, boolean correct) {
        Question question = Question.builder().type(type).options(new ArrayList<>()).build();
        question.setId(id);
        question.getOptions().add(option(optionId, question, correct));
        return question;
    }

    private AnswerOption option(Long id, Question question, boolean correct) {
        AnswerOption option = AnswerOption.builder().question(question).isCorrect(correct).build();
        option.setId(id);
        return option;
    }
}
