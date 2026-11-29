package com.kmp.mephi.studsys;

import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.*;
import com.kmp.mephi.studsys.service.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LearningFlowIT {
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired CourseRepository courses;
    @Autowired ModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;
    @Autowired EnrollmentRepository enrollments;
    @Autowired QuizRepository quizzes;
    @Autowired QuestionRepository questions;
    @Autowired AnswerOptionRepository options;
    @Autowired ProfileRepository profiles;
    @Autowired CourseReviewRepository reviews;
    @Autowired EnrollmentService enrollmentService;
    @Autowired AssignmentService assignmentService;
    @Autowired CourseService courseService;
    @Autowired QuizService quizService;
    @Autowired ProfileService profileService;
    @Autowired ReviewService reviewService;
    @Autowired UserService userService;
    @Autowired EntityManager entityManager;

    private User teacher;
    private User student;
    private Category category;
    private Course course;
    private ModuleEntity module;
    private Lesson lesson;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        teacher = users.save(User.builder().name("Teacher").email("teacher-" + suffix + "@test.local")
                .passwordHash("x").role(Role.TEACHER).build());
        student = users.save(User.builder().name("Student").email("student-" + suffix + "@test.local")
                .passwordHash("x").role(Role.STUDENT).build());
        category = categories.save(Category.builder().name("Category-" + suffix).build());
        course = courses.save(Course.builder().title("Course-" + suffix).description("Description")
                .category(category).teacher(teacher).build());
        module = modules.save(ModuleEntity.builder().course(course).title("Module").orderIndex(1).build());
        course.getModules().add(module);
        lesson = lessons.save(Lesson.builder().module(module).title("Lesson").content("Content").build());
        module.getLessons().add(lesson);
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
                User admin = users.save(User.builder().name("Admin").email("admin-" + suffix + "@test.local")
                        .passwordHash("x").role(Role.ADMIN).build());
                authenticate(admin);
            } else if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_TEACHER"))) authenticate(teacher);
            else authenticate(student);
        }
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void enrollmentCreatesRecordAndProvidesBothLists() {
        Enrollment saved = enrollmentService.enroll(student.getId(), course.getId());

        assertThat(saved.getId()).isNotNull();
        authenticate(teacher);
        assertThat(enrollmentService.getCourseEnrollments(course.getId())).hasSize(1);
        authenticate(student);
        assertThat(enrollmentService.getStudentEnrollments(student.getId())).hasSize(1);
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void duplicateEnrollmentIsRejected() {
        enrollmentService.enroll(student.getId(), course.getId());
        assertThatThrownBy(() -> enrollmentService.enroll(student.getId(), course.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already enrolled");
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanUnenroll() {
        enrollmentService.enroll(student.getId(), course.getId());
        enrollmentService.unenroll(student.getId(), course.getId());
        assertThat(enrollments.existsByStudent_IdAndCourse_Id(student.getId(), course.getId())).isFalse();
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void assignmentCanBeCreatedAndUpdated() {
        Assignment assignment = assignmentService.create(lesson.getId(), "HW", "Initial",
                LocalDateTime.now().plusDays(2), 100);
        Assignment updated = assignmentService.update(assignment.getId(), "HW updated", "Changed",
                assignment.getDueDate(), 80);

        assertThat(updated.getTitle()).isEqualTo("HW updated");
        assertThat(updated.getMaxScore()).isEqualTo(80);
        assertThat(assignmentService.getByLesson(lesson.getId())).hasSize(1);
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void enrolledStudentCanSubmitAssignment() {
        Assignment assignment = assignment("Assignment");
        enrollDirectly();

        Submission submission = assignmentService.submit(assignment.getId(), student.getId(), "Solution");

        assertThat(submission.getId()).isNotNull();
        assertThat(assignmentService.getByStudent(student.getId())).hasSize(1);
        authenticate(teacher);
        assertThat(assignmentService.getByAssignment(assignment.getId())).hasSize(1);
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void duplicateSubmissionIsRejected() {
        Assignment assignment = assignment("Unique submission");
        enrollDirectly();
        assignmentService.submit(assignment.getId(), student.getId(), "First");

        assertThatThrownBy(() -> assignmentService.submit(assignment.getId(), student.getId(), "Second"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void teacherCanGradeSubmission() {
        Assignment assignment = assignment("Graded work");
        enrollDirectly();
        Submission submission = submissions.save(Submission.builder()
                .assignment(assignment).student(student).content("Solution").build());

        Submission graded = assignmentService.grade(submission.getId(), 75, "Good");

        assertThat(graded.getScore()).isEqualTo(75);
        assertThat(graded.getFeedback()).isEqualTo("Good");
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void quizAttemptIsAutomaticallyScored() {
        QuizFixture fixture = quizFixture();

        QuizSubmission result = quizService.evaluateAndSubmit(
                fixture.quiz().getId(), student.getId(), Map.of(fixture.question().getId(), Set.of(fixture.correct().getId())));

        assertThat(result.getScore()).isEqualTo(100);
        assertThat(quizService.getResultsByStudent(student.getId())).hasSize(1);
        authenticate(teacher);
        assertThat(quizService.getResultsByQuiz(fixture.quiz().getId())).hasSize(1);
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void wrongQuizAnswerScoresZero() {
        QuizFixture fixture = quizFixture();
        QuizSubmission result = quizService.evaluateAndSubmit(
                fixture.quiz().getId(), student.getId(), Map.of(fixture.question().getId(), Set.of(fixture.wrong().getId())));
        assertThat(result.getScore()).isZero();
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void courseCanBeUpdatedAndFetchedWithContent() {
        Course updated = courseService.updateCourse(course.getId(), "Updated " + course.getTitle(),
                "New description", category.getId(), teacher.getId());
        Course graph = courseService.getCourseGraph(course.getId());

        assertThat(updated.getDescription()).isEqualTo("New description");
        assertThat(graph.getModules()).hasSize(1);
        assertThat(graph.getModules().get(0).getLessons()).hasSize(1);
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void deletingCourseCascadesToModulesAndLessons() {
        Long courseId = course.getId();
        Long moduleId = module.getId();
        Long lessonId = lesson.getId();

        courseService.deleteCourse(courseId);
        courses.flush();
        entityManager.clear();

        assertThat(courses.findById(courseId)).isEmpty();
        assertThat(modules.findById(moduleId)).isEmpty();
        assertThat(lessons.findById(lessonId)).isEmpty();
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void profileCanBeCreatedReadUpdatedAndDeleted() {
        Profile created = profileService.upsert(student.getId(), "Bio", "avatar.png");
        Profile updated = profileService.upsert(student.getId(), "New bio", "new-avatar.png");

        assertThat(updated.getId()).isEqualTo(created.getId());
        assertThat(profileService.getByUser(student.getId()).getBio()).isEqualTo("New bio");
        profileService.delete(student.getId());
        assertThat(profiles.findByUser_Id(student.getId())).isEmpty();
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void enrolledStudentCanLeaveOneReview() {
        enrollDirectly();
        CourseReview review = reviewService.create(course.getId(), student.getId(), 5, "Excellent");

        assertThat(reviewService.getByCourse(course.getId())).hasSize(1);
        assertThatThrownBy(() -> reviewService.create(course.getId(), student.getId(), 4, "Again"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateUpdateAndDeleteUser() {
        User created = userService.create("New user", "NEW@example.com", "secret1", Role.STUDENT);
        User updated = userService.update(created.getId(), "Updated", "updated@example.com", Role.STUDENT, null);
        assertThat(updated.getName()).isEqualTo("Updated");

        userService.delete(created.getId());
        users.flush();
        entityManager.clear();
        assertThat(users.findById(created.getId())).isEmpty();
    }

    @Test
    void missingCourseProducesNotFound() {
        assertThatThrownBy(() -> courseService.getCourseGraph(-1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Course not found");
    }

    private Assignment assignment(String title) {
        return assignments.save(Assignment.builder().lesson(lesson).title(title)
                .description("Description").dueDate(LocalDateTime.now().plusDays(3)).maxScore(100).build());
    }

    private void enrollDirectly() {
        if (!enrollments.existsByStudent_IdAndCourse_Id(student.getId(), course.getId())) {
            enrollments.save(Enrollment.builder().student(student).course(course).build());
        }
    }

    private QuizFixture quizFixture() {
        enrollDirectly();
        Quiz quiz = quizzes.save(Quiz.builder().module(module).title("Quiz").timeLimitSeconds(300).build());
        Question question = questions.save(Question.builder().quiz(quiz).text("Question")
                .type(QuestionType.SINGLE_CHOICE).build());
        AnswerOption correct = options.save(AnswerOption.builder().question(question).text("Correct").isCorrect(true).build());
        AnswerOption wrong = options.save(AnswerOption.builder().question(question).text("Wrong").isCorrect(false).build());
        quiz.getQuestions().add(question);
        question.getOptions().add(correct);
        question.getOptions().add(wrong);
        return new QuizFixture(quiz, question, correct, wrong);
    }

    private void authenticate(User user) {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(user.getEmail(), null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + user.getRole()))));
    }

    private record QuizFixture(Quiz quiz, Question question, AnswerOption correct, AnswerOption wrong) {}
}
