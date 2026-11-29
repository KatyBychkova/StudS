package com.kmp.mephi.studsys;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Deliberately no test transaction: each HTTP request ends its own persistence context.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiWorkflowIT {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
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
    @Autowired QuizSubmissionRepository results;
    @Autowired ProfileRepository profiles;
    @Autowired TagRepository tags;
    @Autowired CourseReviewRepository reviews;

    User teacher, student, other, admin;
    Category category;
    Course course;
    ModuleEntity module;
    Lesson lesson;

    @BeforeEach
    void fixture() {
        teacher = person(Role.TEACHER);
        student = person(Role.STUDENT);
        other = person(Role.STUDENT);
        admin = person(Role.ADMIN);
        category = categories.save(Category.builder().name("Category-" + UUID.randomUUID()).build());
        course = courses.save(Course.builder().title("Course-" + UUID.randomUUID()).category(category).teacher(teacher).build());
        module = modules.save(ModuleEntity.builder().course(course).title("Module").orderIndex(1).build());
        lesson = lessons.save(Lesson.builder().module(module).title("Lesson").build());
    }

    @Test
    void courseAndContentCrudWorksAcrossRequestBoundaries() throws Exception {
        JsonNode created = request(post("/api/courses"), teacher, Map.of("title", "Created-" + UUID.randomUUID(),
                "description", "Initial", "categoryId", category.getId(), "teacherId", teacher.getId()), 201);
        long id = created.path("id").asLong();
        JsonNode first = request(post("/api/courses/{id}/modules", id), teacher, Map.of("title", "Second", "orderIndex", 2), 201);
        JsonNode second = request(post("/api/courses/{id}/modules", id), teacher, Map.of("title", "First", "orderIndex", 1), 201);
        long moduleId = second.path("id").asLong();
        JsonNode item = request(post("/api/modules/{id}/lessons", moduleId), teacher, Map.of("title", "New lesson", "content", "Text"), 201);
        long lessonId = item.path("id").asLong();
        request(put("/api/modules/{id}", moduleId), teacher, Map.of("title", "Updated module", "orderIndex", 0), 200);
        request(put("/api/lessons/{id}", lessonId), teacher, Map.of("title", "Updated lesson", "content", "New text"), 200);
        JsonNode graph = request(get("/api/courses/{id}", id), student, null, 200);
        assertThat(graph.path("modules").get(0).path("title").asText()).isEqualTo("Updated module");
        assertThat(graph.path("modules").get(0).path("lessons").get(0).path("content").asText()).isEqualTo("New text");
        request(put("/api/courses/{id}", id), teacher, Map.of("title", "Renamed-" + UUID.randomUUID(),
                "description", "Updated", "categoryId", category.getId(), "teacherId", teacher.getId()), 200);
        request(delete("/api/lessons/{id}", lessonId), teacher, null, 204);
        request(delete("/api/modules/{id}", first.path("id").asLong()), teacher, null, 204);
        request(delete("/api/courses/{id}", id), teacher, null, 204);
        assertThat(courses.findById(id)).isEmpty();
        assertThat(modules.findById(moduleId)).isEmpty();
    }

    @Test
    void enrolledStudentSubmitsOnceAndTeacherGrades() throws Exception {
        long assignmentId = createAssignment(100);
        request(put("/api/assignments/{id}", assignmentId), teacher,
                Map.of("title", "Updated homework", "description", "New description", "maxScore", 100), 200);
        request(post("/api/enrollments"), student, Map.of("userId", student.getId(), "courseId", course.getId()), 201);
        request(post("/api/enrollments"), student, Map.of("userId", student.getId(), "courseId", course.getId()), 409);
        JsonNode submitted = request(post("/api/assignments/{id}/submit", assignmentId), student,
                Map.of("studentId", student.getId(), "content", "My solution"), 201);
        request(post("/api/assignments/{id}/submit", assignmentId), student,
                Map.of("studentId", student.getId(), "content", "Duplicate"), 409);
        long submissionId = submitted.path("id").asLong();
        request(put("/api/submissions/{id}/grade", submissionId), teacher, Map.of("score", 85, "feedback", "Good"), 200);
        JsonNode saved = request(get("/api/submissions/{id}", submissionId), student, null, 200);
        assertThat(saved.path("score").asInt()).isEqualTo(85);
        request(get("/api/assignments/{id}/submissions", assignmentId), teacher, null, 200);
        request(get("/api/assignments/student/{id}/submissions", student.getId()), student, null, 200);
        request(get("/api/enrollments/course/{id}", course.getId()), teacher, null, 200);
        request(get("/api/enrollments/student/{id}", student.getId()), student, null, 200);
        request(delete("/api/enrollments").param("userId", student.getId().toString()).param("courseId", course.getId().toString()), student, null, 204);
        assertThat(enrollments.existsByStudent_IdAndCourse_Id(student.getId(), course.getId())).isFalse();
    }

    @Test
    void quizCrudAndScoringWorkWithoutOpenSessionInView() throws Exception {
        JsonNode quiz = createQuiz();
        long quizId = quiz.path("id").asLong();
        JsonNode question = request(post("/api/quizzes/{id}/questions", quizId), teacher,
                Map.of("text", "Question", "type", "SINGLE_CHOICE"), 201);
        long questionId = question.path("id").asLong();
        JsonNode option = request(post("/api/quizzes/questions/{id}/options", questionId), teacher,
                Map.of("text", "Correct", "correct", true), 201);
        long optionId = option.path("id").asLong();
        request(post("/api/quizzes/questions/{id}/options", questionId), teacher, Map.of("text", "Wrong", "correct", false), 201);
        request(put("/api/quizzes/{id}", quizId), teacher, Map.of("title", "Updated quiz", "timeLimitSeconds", 120), 200);
        request(put("/api/quizzes/questions/{id}", questionId), teacher, Map.of("text", "Updated question", "type", "MULTIPLE_CHOICE"), 200);
        request(put("/api/quizzes/options/{id}", optionId), teacher, Map.of("text", "Updated option", "correct", true), 200);
        enroll();
        JsonNode result = request(post("/api/quizzes/{id}/attempts", quizId), student,
                Map.of("studentId", student.getId(), "answers", Map.of("" + questionId, new long[]{optionId})), 201);
        assertThat(result.path("score").asInt()).isEqualTo(100);
        request(get("/api/quizzes/{id}/results", quizId), teacher, null, 200);
        request(get("/api/quizzes/student/{id}/results", student.getId()), student, null, 200);
        request(get("/api/quizzes/questions/{id}", questionId), teacher, null, 200);
        request(get("/api/quizzes/options/{id}", optionId), teacher, null, 200);
        request(delete("/api/quizzes/options/{id}", optionId), teacher, null, 204);
        request(delete("/api/quizzes/questions/{id}", questionId), teacher, null, 204);
        request(delete("/api/quizzes/{id}", quizId), teacher, null, 204);
        assertThat(results.findByQuiz_IdOrderByTakenAtDesc(quizId)).isEmpty();
    }

    @Test
    void profileReviewAndCatalogCrudWorks() throws Exception {
        request(put("/api/users/{id}/profile", student.getId()), student, Map.of("bio", "First", "avatarUrl", "a".repeat(1000)), 200);
        request(put("/api/users/{id}/profile", student.getId()), student, Map.of("bio", "Updated"), 200);
        assertThat(request(get("/api/users/{id}/profile", student.getId()), student, null, 200).path("bio").asText()).isEqualTo("Updated");
        request(delete("/api/users/{id}/profile", student.getId()), student, null, 204);
        request(get("/api/users/{id}/profile", student.getId()), student, null, 404);
        enroll();
        JsonNode review = request(post("/api/courses/{id}/reviews", course.getId()), student,
                Map.of("studentId", student.getId(), "rating", 5, "comment", "Great"), 201);
        long reviewId = review.path("id").asLong();
        request(put("/api/reviews/{id}", reviewId), student, Map.of("rating", 4, "comment", "Updated"), 200);
        assertThat(request(get("/api/reviews/{id}", reviewId), student, null, 200).path("rating").asInt()).isEqualTo(4);
        request(delete("/api/reviews/{id}", reviewId), student, null, 204);
        for (String resource : new String[]{"categories", "tags"}) {
            long id = request(post("/api/" + resource), teacher, Map.of("name", "New-" + UUID.randomUUID()), 201).path("id").asLong();
            request(put("/api/" + resource + "/{id}", id), teacher, Map.of("name", "Updated-" + UUID.randomUUID()), 200);
            request(get("/api/" + resource + "/{id}", id), student, null, 200);
            request(delete("/api/" + resource + "/{id}", id), teacher, null, 204);
        }
    }

    @Test
    void tagsCanBeAssignedAndRemovedWithoutDeletingCourses() throws Exception {
        long tagId = request(post("/api/tags"), teacher, Map.of("name", "Tag-" + UUID.randomUUID()), 201).path("id").asLong();
        request(put("/api/courses/{id}/tags", course.getId()), teacher, Map.of("tagIds", new long[]{tagId}), 200);
        JsonNode graph = request(get("/api/courses/{id}", course.getId()), student, null, 200);
        assertThat(graph.path("tags").get(0).path("id").asLong()).isEqualTo(tagId);
        request(get("/api/courses"), student, null, 200);
        request(delete("/api/tags/{id}", tagId), teacher, null, 204);
        assertThat(request(get("/api/courses/{id}", course.getId()), student, null, 200).path("tags").size()).isZero();
        assertThat(courses.existsById(course.getId())).isTrue();
    }

    @Test
    void studentCannotActForAnotherStudentOrReadTheirWork() throws Exception {
        long assignmentId = createAssignment(100);
        enroll();
        request(post("/api/enrollments"), student, Map.of("userId", other.getId(), "courseId", course.getId()), 403);
        request(post("/api/assignments/{id}/submit", assignmentId), student, Map.of("studentId", other.getId(), "content", "Forged"), 403);
        long id = request(post("/api/assignments/{id}/submit", assignmentId), student,
                Map.of("studentId", student.getId(), "content", "Own work"), 201).path("id").asLong();
        request(get("/api/submissions/{id}", id), other, null, 403);
        request(get("/api/assignments/student/{id}/submissions", student.getId()), other, null, 403);
        request(put("/api/users/{id}/profile", student.getId()), other, Map.of("bio", "Forged"), 403);
    }

    @Test
    void otherTeacherCannotEditOrGradeThisCourse() throws Exception {
        User stranger = person(Role.TEACHER);
        request(post("/api/courses/{id}/modules", course.getId()), stranger, Map.of("title", "Forged", "orderIndex", 0), 403);
        request(delete("/api/courses/{id}", course.getId()), stranger, null, 403);
        long assignmentId = createAssignment(100);
        Submission submission = submissions.save(Submission.builder().assignment(assignments.findById(assignmentId).orElseThrow())
                .student(student).content("Work").build());
        request(put("/api/submissions/{id}/grade", submission.getId()), stranger, Map.of("score", 100), 403);
    }

    @Test
    void studentsDoNotReceiveTheQuizAnswerKey() throws Exception {
        long quizId = createQuiz().path("id").asLong();
        long questionId = request(post("/api/quizzes/{id}/questions", quizId), teacher,
                Map.of("text", "Question", "type", "SINGLE_CHOICE"), 201).path("id").asLong();
        request(post("/api/quizzes/questions/{id}/options", questionId), teacher, Map.of("text", "Correct", "correct", true), 201);
        JsonNode view = request(get("/api/quizzes/{id}", quizId), student, null, 200);
        assertThat(view.path("questions").get(0).path("options").get(0).has("correct")).isFalse();
        request(get("/api/quizzes/questions/{id}", questionId), student, null, 403);
    }

    @Test
    void quizRequiresEnrollmentAndValidNestedAnswers() throws Exception {
        long id = createQuiz().path("id").asLong();
        request(post("/api/quizzes/{id}/attempts", id), student, Map.of("studentId", student.getId(), "answers", Map.of("999", new long[]{1})), 409);
        enroll();
        long questionId = request(post("/api/quizzes/{id}/questions", id), teacher, Map.of("text", "Q", "type", "SINGLE_CHOICE"), 201).path("id").asLong();
        request(post("/api/quizzes/questions/{id}/options", questionId), teacher, Map.of("text", "A", "correct", true), 201);
        request(post("/api/quizzes/{id}/attempts", id), student, Map.of("studentId", student.getId(), "answers", Map.of("999", new long[]{1})), 400);
        mvc.perform(post("/api/quizzes/{id}/attempts", id).with(user(student.getEmail()).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"studentId\":" + student.getId() + ",\"answers\":{\"1\":null}}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inputAndLoginErrorsAreStructured() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"bad\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"nobody@example.com\",\"password\":\"bad\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        request(get("/api/courses/not-a-number"), student, null, 400);
        request(delete("/api/enrollments"), student, null, 400);
        mvc.perform(get("/api/courses")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void publicRegistrationCannotCreateStaff() throws Exception {
        for (String role : new String[]{"ADMIN", "TEACHER"}) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("name", "Intruder", "email", "intruder-" + UUID.randomUUID() + "@test.local", "password", "secret1", "role", role))))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.role").exists());
        }
    }

    @Test
    void deadlineAndGradeLimitsAreEnforced() throws Exception {
        Assignment expired = assignments.save(Assignment.builder().lesson(lesson).title("Expired").maxScore(100)
                .dueDate(LocalDateTime.now().minusDays(1)).build());
        enroll();
        request(post("/api/assignments/{id}/submit", expired.getId()), student, Map.of("studentId", student.getId(), "content", "Late"), 409);
        long id = createAssignment(100);
        long submissionId = request(post("/api/assignments/{id}/submit", id), student, Map.of("studentId", student.getId(), "content", "Work"), 201).path("id").asLong();
        request(put("/api/submissions/{id}/grade", submissionId), teacher, Map.of("score", 101), 409);
        request(put("/api/submissions/{id}/grade", submissionId), teacher, Map.of("score", -1), 400);
        request(put("/api/submissions/{id}/grade", submissionId), teacher, Map.of("score", 90), 200);
        request(put("/api/assignments/{id}", id), teacher,
                Map.of("lessonId", lesson.getId(), "title", "Changed", "description", "Description", "maxScore", 80), 409);
    }

    @Test
    void deletingCourseRemovesAllDependentsAndPreservesSharedEntities() throws Exception {
        long assignmentId = createAssignment(100);
        enroll();
        request(post("/api/assignments/{id}/submit", assignmentId), student, Map.of("studentId", student.getId(), "content", "Work"), 201);
        long quizId = createQuiz().path("id").asLong();
        long questionId = request(post("/api/quizzes/{id}/questions", quizId), teacher, Map.of("text", "Q", "type", "SINGLE_CHOICE"), 201).path("id").asLong();
        long optionId = request(post("/api/quizzes/questions/{id}/options", questionId), teacher, Map.of("text", "A", "correct", true), 201).path("id").asLong();
        request(post("/api/quizzes/{id}/attempts", quizId), student, Map.of("studentId", student.getId(), "answers", Map.of("" + questionId, new long[]{optionId})), 201);
        request(post("/api/courses/{id}/reviews", course.getId()), student, Map.of("studentId", student.getId(), "rating", 5), 201);
        long tagId = request(post("/api/tags"), teacher, Map.of("name", "Shared-" + UUID.randomUUID()), 201).path("id").asLong();
        request(put("/api/courses/{id}/tags", course.getId()), teacher, Map.of("tagIds", new long[]{tagId}), 200);
        request(delete("/api/courses/{id}", course.getId()), teacher, null, 204);
        assertThat(modules.findById(module.getId())).isEmpty();
        assertThat(lessons.findById(lesson.getId())).isEmpty();
        assertThat(assignments.findById(assignmentId)).isEmpty();
        assertThat(submissions.findByAssignment_IdOrderBySubmittedAtDesc(assignmentId)).isEmpty();
        assertThat(enrollments.findByCourse_IdOrderByEnrollDateDesc(course.getId())).isEmpty();
        assertThat(quizzes.findById(quizId)).isEmpty();
        assertThat(questions.findById(questionId)).isEmpty();
        assertThat(options.findById(optionId)).isEmpty();
        assertThat(results.findByQuiz_IdOrderByTakenAtDesc(quizId)).isEmpty();
        assertThat(reviews.findByCourse_IdOrderByCreatedAtReviewDesc(course.getId())).isEmpty();
        assertThat(tags.existsById(tagId)).isTrue();
        assertThat(users.existsById(student.getId())).isTrue();
        assertThat(users.existsById(teacher.getId())).isTrue();
        assertThat(categories.existsById(category.getId())).isTrue();
    }

    @Test
    void assignedTeacherCannotBecomeStudentOrBeDeleted() throws Exception {
        request(put("/api/users/{id}", teacher.getId()), admin,
                Map.of("name", "Teacher", "email", teacher.getEmail(), "role", "STUDENT"), 409);
        request(delete("/api/users/{id}", teacher.getId()), admin, null, 409);
        request(delete("/api/categories/{id}", category.getId()), teacher, null, 409);
    }

    @Test
    void openApiAndUserInterfaceAreAvailable() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/courses']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        request(get("/api/users/me"), student, null, 200);
    }

    private User person(Role role) {
        return users.save(User.builder().name(role.name()).email(UUID.randomUUID() + "@test.local").passwordHash("x").role(role).build());
    }

    private void enroll() {
        enrollments.save(Enrollment.builder().course(course).student(student).build());
    }

    private long createAssignment(int maxScore) throws Exception {
        return request(post("/api/assignments"), teacher, Map.of("lessonId", lesson.getId(), "title", "Homework",
                "description", "Description", "maxScore", maxScore), 201).path("id").asLong();
    }

    private JsonNode createQuiz() throws Exception {
        return request(post("/api/quizzes"), teacher, Map.of("moduleId", module.getId(), "title", "Quiz", "timeLimitSeconds", 300), 201);
    }

    private JsonNode request(MockHttpServletRequestBuilder builder, User actor, Object body, int statusCode) throws Exception {
        builder.with(user(actor.getEmail()).roles(actor.getRole().name()));
        if (body != null) builder.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        String response = mvc.perform(builder).andExpect(status().is(statusCode)).andReturn().getResponse().getContentAsString();
        return response.isBlank() ? json.nullNode() : json.readTree(response);
    }
}
