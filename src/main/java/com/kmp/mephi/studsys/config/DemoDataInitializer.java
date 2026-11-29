package com.kmp.mephi.studsys.config;

import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
@org.springframework.context.annotation.Profile("dev")
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final CourseRepository courses;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final EnrollmentRepository enrollments;
    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final AnswerOptionRepository options;
    private final QuizSubmissionRepository quizSubmissions;
    private final CourseReviewRepository reviews;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;

        User admin = saveUser("Admin", "admin@studsys.local", Role.ADMIN);
        User teacher = saveUser("Irina Teacher", "teacher@studsys.local", Role.TEACHER);
        User student = saveUser("Alex Student", "student@studsys.local", Role.STUDENT);
        saveUser("Maria Student", "maria@studsys.local", Role.STUDENT);

        profiles.save(Profile.builder().user(teacher).bio("Java and Hibernate teacher").build());
        profiles.save(Profile.builder().user(student).bio("Beginner Java developer").build());

        Category programming = categories.save(Category.builder().name("Programming").build());
        Tag java = tags.save(Tag.builder().name("Java").build());
        Tag hibernate = tags.save(Tag.builder().name("Hibernate").build());

        Course course = Course.builder()
                .title("Hibernate and JPA fundamentals")
                .description("Entities, relationships, repositories, transactions and lazy loading")
                .category(programming).teacher(teacher)
                .startAt(LocalDateTime.now()).build();
        course.getTags().add(java);
        course.getTags().add(hibernate);
        course = courses.save(course);

        ModuleEntity firstModule = modules.save(ModuleEntity.builder()
                .course(course).title("JPA entity model").orderIndex(1).build());
        ModuleEntity secondModule = modules.save(ModuleEntity.builder()
                .course(course).title("Repositories and transactions").orderIndex(2).build());

        Lesson firstLesson = lessons.save(Lesson.builder().module(firstModule)
                .title("Entities and relationships").content("Learn @Entity, @OneToMany and @ManyToOne").build());
        lessons.save(Lesson.builder().module(firstModule)
                .title("One-to-one and many-to-many").content("Profile, tags and join tables").build());
        lessons.save(Lesson.builder().module(secondModule)
                .title("Lazy loading").content("LazyInitializationException and fetch strategies").build());

        Assignment assignment = assignments.save(Assignment.builder().lesson(firstLesson)
                .title("Design a course entity model")
                .description("Create entities and configure their relationships")
                .dueDate(LocalDateTime.now().plusDays(14)).maxScore(100).build());

        enrollments.save(Enrollment.builder().student(student).course(course).build());
        submissions.save(Submission.builder().assignment(assignment).student(student)
                .content("My entity model solution").score(90).feedback("Good work").build());

        Quiz quiz = quizzes.save(Quiz.builder().module(firstModule)
                .title("JPA basics quiz").timeLimitSeconds(600).build());
        Question question = questions.save(Question.builder().quiz(quiz)
                .text("Which annotation marks a JPA entity?").type(QuestionType.SINGLE_CHOICE).build());
        AnswerOption correct = options.save(AnswerOption.builder()
                .question(question).text("@Entity").isCorrect(true).build());
        options.save(AnswerOption.builder().question(question).text("@RestController").isCorrect(false).build());
        quizSubmissions.save(QuizSubmission.builder().quiz(quiz).student(student).score(100).build());

        reviews.save(CourseReview.builder().course(course).student(student)
                .rating(5).comment("Clear and practical course").build());

        log.info("Demo data initialized: course id={}, teacher={}, student={}, correct option id={}",
                course.getId(), teacher.getEmail(), student.getEmail(), correct.getId());
        log.info("Demo login for admin: {}", admin.getEmail());
    }

    private User saveUser(String name, String email, Role role) {
        return users.save(User.builder().name(name).email(email)
                .passwordHash(passwordEncoder.encode("password")).role(role).build());
    }
}
