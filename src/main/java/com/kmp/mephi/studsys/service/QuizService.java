package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuizService {
    private final QuizRepository quizRepo;
    private final ModuleRepository moduleRepo;
    private final QuestionRepository questionRepo;
    private final AnswerOptionRepository answerOptionRepo;
    private final QuizSubmissionRepository quizSubmissionRepo;
    private final UserRepository userRepo;
    private final QuizScoringService scoringService;
    private final com.kmp.mephi.studsys.security.AccessService access;
    private final EnrollmentRepository enrollmentRepo;

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Quiz create(Long moduleId, String title, Integer timeLimitSeconds) {
        ModuleEntity module = moduleRepo.findById(moduleId)
                .orElseThrow(() -> new NotFoundException("Module not found: " + moduleId));
        access.requireTeacher(module.getCourse());
        if (quizRepo.existsByModule_Id(moduleId)) {
            throw new ConflictException("Module already has a quiz: " + moduleId);
        }
        Quiz quiz = quizRepo.save(Quiz.builder()
                .module(module).title(title).timeLimitSeconds(timeLimitSeconds).build());
        module.setQuiz(quiz);
        return quiz;
    }

    @Transactional(readOnly = true)
    public Quiz get(Long id) {
        Quiz quiz = quizRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Quiz not found: " + id));
        quiz.getQuestions().forEach(question -> question.getOptions().size());
        return quiz;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Question addQuestion(Long quizId, String text, QuestionType type) {
        Quiz quiz = quizRepo.findById(quizId)
                .orElseThrow(() -> new NotFoundException("Quiz not found: " + quizId));
        access.requireTeacher(quiz.getModule().getCourse());
        Question question = Question.builder().quiz(quiz).text(text).type(type).build();
        quiz.getQuestions().add(question);
        return questionRepo.save(question);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public AnswerOption addOption(Long questionId, String text, boolean correct) {
        Question question = questionRepo.findById(questionId)
                .orElseThrow(() -> new NotFoundException("Question not found: " + questionId));
        access.requireTeacher(question.getQuiz().getModule().getCourse());
        if (correct && question.getType() == QuestionType.SINGLE_CHOICE
                && question.getOptions().stream().anyMatch(AnswerOption::isCorrect)) {
            throw new ConflictException("Single-choice question already has a correct option");
        }
        AnswerOption option = AnswerOption.builder().question(question).text(text).isCorrect(correct).build();
        question.getOptions().add(option);
        return answerOptionRepo.save(option);
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public QuizSubmission evaluateAndSubmit(Long quizId, Long studentId, Map<Long, Set<Long>> answers) {
        access.requireSelfOrAdmin(studentId);
        Quiz quiz = get(quizId);
        Long courseId = quiz.getModule().getCourse().getId();
        if (!enrollmentRepo.existsByStudent_IdAndCourse_Id(studentId, courseId)) {
            throw new ConflictException("Student must be enrolled before taking the quiz");
        }
        User student = userRepo.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found: " + studentId));
        if (student.getRole() != Role.STUDENT) throw new ConflictException("User is not a student: " + studentId);
        int score = scoringService.calculateScore(quiz, answers);
        QuizSubmission submission = QuizSubmission.builder()
                .quiz(quiz).student(student).score(score).build();
        QuizSubmission saved = quizSubmissionRepo.save(submission);
        log.info("Student id={} completed quiz id={} with score={}", studentId, quizId, score);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<QuizSubmission> getResultsByQuiz(Long quizId) {
        Quiz quiz = get(quizId);
        access.requireTeacher(quiz.getModule().getCourse());
        return quizSubmissionRepo.findByQuiz_IdOrderByTakenAtDesc(quizId);
    }

    @Transactional(readOnly = true)
    public List<QuizSubmission> getResultsByStudent(Long studentId) {
        access.requireSelfOrAdmin(studentId);
        if (!userRepo.existsById(studentId)) throw new NotFoundException("Student not found: " + studentId);
        return quizSubmissionRepo.findByStudent_IdOrderByTakenAtDesc(studentId);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void delete(Long id) {
        Quiz quiz = get(id);
        access.requireTeacher(quiz.getModule().getCourse());
        quiz.getModule().setQuiz(null);
        quizRepo.delete(quiz);
    }
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Quiz update(Long id, String title, Integer timeLimitSeconds) {
        Quiz quiz = get(id);
        access.requireTeacher(quiz.getModule().getCourse());
        quiz.setTitle(title);
        quiz.setTimeLimitSeconds(timeLimitSeconds);
        return quiz;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional(readOnly = true)
    public Question getQuestion(Long id) {
        Question question = questionRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Question not found: " + id));
        access.requireTeacher(question.getQuiz().getModule().getCourse());
        question.getOptions().size();
        return question;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Question updateQuestion(Long id, String text, QuestionType type) {
        Question question = getQuestion(id);
        if (type == QuestionType.SINGLE_CHOICE && question.getOptions().stream().filter(AnswerOption::isCorrect).count() > 1) {
            throw new ConflictException("Remove extra correct options before changing question type");
        }
        question.setText(text);
        question.setType(type);
        return question;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteQuestion(Long id) {
        Question question = getQuestion(id);
        question.getQuiz().getQuestions().remove(question);
        questionRepo.delete(question);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional(readOnly = true)
    public AnswerOption getOption(Long id) {
        AnswerOption option = answerOptionRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Answer option not found: " + id));
        access.requireTeacher(option.getQuestion().getQuiz().getModule().getCourse());
        return option;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public AnswerOption updateOption(Long id, String text, boolean correct) {
        AnswerOption option = getOption(id);
        Question question = option.getQuestion();
        if (correct && question.getType() == QuestionType.SINGLE_CHOICE && question.getOptions().stream()
                .anyMatch(other -> !other.getId().equals(id) && other.isCorrect())) {
            throw new ConflictException("Single-choice question already has a correct option");
        }
        option.setText(text);
        option.setCorrect(correct);
        return option;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteOption(Long id) {
        AnswerOption option = getOption(id);
        option.getQuestion().getOptions().remove(option);
        answerOptionRepo.delete(option);
    }

}
