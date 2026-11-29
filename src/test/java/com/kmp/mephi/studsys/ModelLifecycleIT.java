package com.kmp.mephi.studsys;

import com.kmp.mephi.studsys.config.DemoDataInitializer;
import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ModelLifecycleIT {
    @Autowired EntityManager em;
    @Autowired ApplicationContext context;
    @Autowired CourseRepository courses;
    @Autowired UserRepository users;
    @Autowired TagRepository tags;
    @Autowired CategoryRepository categories;
    @Autowired ModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired AssignmentRepository assignments;
    @Autowired EnrollmentRepository enrollments;
    @Autowired SubmissionRepository submissions;
    @Autowired QuizRepository quizzes;
    @Autowired QuestionRepository questions;
    @Autowired AnswerOptionRepository options;
    @Autowired QuizSubmissionRepository results;
    @Autowired CourseReviewRepository reviews;
    @Autowired ProfileRepository profiles;

    @Test
    void cascadingPersistSavesCompleteCurriculumAndProfile() {
        String unique = UUID.randomUUID().toString();
        User teacher = User.builder().name("Teacher").email(unique + "@test.local").passwordHash("x").role(Role.TEACHER).build();
        Profile profile = Profile.builder().user(teacher).bio("Bio").build();
        teacher.setProfile(profile);
        users.save(teacher);
        Category category = categories.save(Category.builder().name(unique).build());
        Course course = Course.builder().title(unique).category(category).teacher(teacher).build();
        ModuleEntity module = ModuleEntity.builder().course(course).title("Module").build();
        Lesson lesson = Lesson.builder().module(module).title("Lesson").build();
        Assignment assignment = Assignment.builder().lesson(lesson).title("Assignment").maxScore(100).build();
        Quiz quiz = Quiz.builder().module(module).title("Quiz").build();
        Question question = Question.builder().quiz(quiz).text("Question").build();
        AnswerOption option = AnswerOption.builder().question(question).text("Answer").isCorrect(true).build();
        course.getModules().add(module);
        module.getLessons().add(lesson);
        lesson.getAssignments().add(assignment);
        module.setQuiz(quiz);
        quiz.getQuestions().add(question);
        question.getOptions().add(option);

        courses.saveAndFlush(course);
        em.clear();
        Course saved = courses.findById(course.getId()).orElseThrow();
        assertThat(saved.getModules()).hasSize(1);
        assertThat(saved.getModules().get(0).getLessons().get(0).getAssignments()).hasSize(1);
        assertThat(saved.getModules().get(0).getQuiz().getQuestions().get(0).getOptions()).hasSize(1);
        assertThat(users.findById(teacher.getId()).orElseThrow().getProfile().getBio()).isEqualTo("Bio");
    }

    @Test
    void removingStudentCascadesHistoryButPreservesLearningContent() {
        String unique = UUID.randomUUID().toString();
        User teacher = users.save(User.builder().name("Teacher").email("teacher-" + unique + "@test.local").passwordHash("x").role(Role.TEACHER).build());
        User student = users.save(User.builder().name("Student").email("student-" + unique + "@test.local").passwordHash("x").role(Role.STUDENT).build());
        Category category = categories.save(Category.builder().name(unique).build());
        Course course = courses.save(Course.builder().title(unique).teacher(teacher).category(category).build());
        ModuleEntity module = modules.save(ModuleEntity.builder().course(course).title("Module").build());
        Lesson lesson = lessons.save(Lesson.builder().module(module).title("Lesson").build());
        Assignment assignment = assignments.save(Assignment.builder().lesson(lesson).title("HW").maxScore(100).build());
        Quiz quiz = quizzes.save(Quiz.builder().module(module).title("Quiz").build());
        Profile profile = profiles.save(Profile.builder().user(student).bio("Student").build());
        Enrollment enrollment = enrollments.save(Enrollment.builder().course(course).student(student).build());
        Submission submission = submissions.save(Submission.builder().assignment(assignment).student(student).content("Answer").build());
        QuizSubmission result = results.save(QuizSubmission.builder().quiz(quiz).student(student).score(100).build());
        CourseReview review = reviews.save(CourseReview.builder().course(course).student(student).rating(5).build());
        em.flush();
        em.clear();

        users.deleteById(student.getId());
        users.flush();
        em.clear();
        assertThat(profiles.findById(profile.getId())).isEmpty();
        assertThat(enrollments.findById(enrollment.getId())).isEmpty();
        assertThat(submissions.findById(submission.getId())).isEmpty();
        assertThat(results.findById(result.getId())).isEmpty();
        assertThat(reviews.findById(review.getId())).isEmpty();
        assertThat(courses.existsById(course.getId())).isTrue();
        assertThat(assignments.existsById(assignment.getId())).isTrue();
        assertThat(quizzes.existsById(quiz.getId())).isTrue();
        assertThat(users.existsById(teacher.getId())).isTrue();
    }

    @Test
    void demoInitializationCoversAllEntitiesAndIsRepeatable() {
        // The test transaction rolls these changes back; only a dedicated test DB is used.
        courses.deleteAll();
        users.deleteAll();
        tags.deleteAll();
        categories.deleteAll();
        em.flush();
        em.clear();
        DemoDataInitializer initializer = context.getAutowireCapableBeanFactory().createBean(DemoDataInitializer.class);
        initializer.run(new DefaultApplicationArguments());
        em.flush();
        em.clear();
        initializer.run(new DefaultApplicationArguments());
        em.flush();
        em.clear();
        assertThat(users.count()).isEqualTo(4);
        assertThat(profiles.count()).isEqualTo(2);
        assertThat(categories.count()).isEqualTo(1);
        assertThat(tags.count()).isEqualTo(2);
        assertThat(courses.count()).isEqualTo(1);
        assertThat(modules.count()).isEqualTo(2);
        assertThat(lessons.count()).isEqualTo(3);
        assertThat(assignments.count()).isEqualTo(1);
        assertThat(enrollments.count()).isEqualTo(1);
        assertThat(submissions.count()).isEqualTo(1);
        assertThat(quizzes.count()).isEqualTo(1);
        assertThat(questions.count()).isEqualTo(1);
        assertThat(options.count()).isEqualTo(2);
        assertThat(results.count()).isEqualTo(1);
        assertThat(reviews.count()).isEqualTo(1);
        assertThat(courses.findAll().get(0).getTags()).hasSize(2);
    }
}
