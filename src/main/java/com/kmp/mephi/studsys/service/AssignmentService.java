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

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssignmentService {
    private final AssignmentRepository assignmentRepo;
    private final LessonRepository lessonRepo;
    private final SubmissionRepository submissionRepo;
    private final UserRepository userRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Assignment create(Long lessonId, String title, String description,
                             LocalDateTime dueDate, Integer maxScore) {
        Lesson lesson = lessonRepo.findById(lessonId)
                .orElseThrow(() -> new NotFoundException("Lesson not found: " + lessonId));
        access.requireTeacher(lesson.getModule().getCourse());
        Assignment assignment = Assignment.builder()
                .lesson(lesson).title(title).description(description)
                .dueDate(dueDate).maxScore(maxScore).build();
        lesson.getAssignments().add(assignment);
        return assignmentRepo.save(assignment);
    }

    @Transactional(readOnly = true)
    public Assignment get(Long id) {
        return assignmentRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Assignment not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Assignment> getByLesson(Long lessonId) {
        if (!lessonRepo.existsById(lessonId)) throw new NotFoundException("Lesson not found: " + lessonId);
        return assignmentRepo.findByLesson_IdOrderByDueDateAsc(lessonId);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Assignment update(Long id, String title, String description,
                             LocalDateTime dueDate, Integer maxScore) {
        Assignment assignment = get(id);
        access.requireTeacher(assignment.getLesson().getModule().getCourse());
        if (assignment.getSubmissions().stream().anyMatch(s -> s.getScore() != null && s.getScore() > maxScore)) {
            throw new ConflictException("Maximum score cannot be less than an existing grade");
        }
        assignment.setTitle(title);
        assignment.setDescription(description);
        assignment.setDueDate(dueDate);
        assignment.setMaxScore(maxScore);
        return assignmentRepo.save(assignment);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void delete(Long id) {
        Assignment assignment = get(id);
        access.requireTeacher(assignment.getLesson().getModule().getCourse());
        assignment.getLesson().getAssignments().remove(assignment);
        assignmentRepo.delete(assignment);
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public Submission submit(Long assignmentId, Long studentId, String content) {
        access.requireSelfOrAdmin(studentId);
        Assignment assignment = get(assignmentId);
        if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now())) {
            throw new ConflictException("Assignment deadline has passed");
        }
        User student = getStudent(studentId);
        Long courseId = assignment.getLesson().getModule().getCourse().getId();
        if (!enrollmentRepo.existsByStudent_IdAndCourse_Id(studentId, courseId)) {
            throw new ConflictException("Student must be enrolled in the course before submitting work");
        }
        if (submissionRepo.existsByAssignment_IdAndStudent_Id(assignmentId, studentId)) {
            throw new ConflictException("Submission already exists for this student and assignment");
        }
        Submission submission = Submission.builder()
                .assignment(assignment).student(student).content(content).build();
        Submission saved = submissionRepo.save(submission);
        log.info("Student id={} submitted assignment id={}", studentId, assignmentId);
        return saved;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Submission grade(Long submissionId, int score, String feedback) {
        Submission submission = getSubmission(submissionId);
        access.requireTeacher(submission.getAssignment().getLesson().getModule().getCourse());
        int maxScore = submission.getAssignment().getMaxScore();
        if (score < 0 || score > maxScore) {
            throw new ConflictException("Score must not exceed assignment maximum: " + maxScore);
        }
        submission.setScore(score);
        submission.setFeedback(feedback);
        log.info("Graded submission id={} with score={}", submissionId, score);
        return submissionRepo.save(submission);
    }

    @Transactional(readOnly = true)
    public Submission getSubmission(Long id) {
        Submission submission = submissionRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Submission not found: " + id));
        access.requireStudentOrTeacher(submission.getStudent().getId(), submission.getAssignment().getLesson().getModule().getCourse());
        return submission;
    }

    @Transactional(readOnly = true)
    public List<Submission> getByAssignment(Long assignmentId) {
        Assignment assignment = get(assignmentId);
        access.requireTeacher(assignment.getLesson().getModule().getCourse());
        return submissionRepo.findByAssignment_IdOrderBySubmittedAtDesc(assignmentId);
    }

    @Transactional(readOnly = true)
    public List<Submission> getByStudent(Long studentId) {
        access.requireSelfOrAdmin(studentId);
        if (!userRepo.existsById(studentId)) throw new NotFoundException("Student not found: " + studentId);
        return submissionRepo.findByStudent_IdOrderBySubmittedAtDesc(studentId);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteSubmission(Long id) {
        Submission submission = getSubmission(id);
        access.requireTeacher(submission.getAssignment().getLesson().getModule().getCourse());
        submission.getAssignment().getSubmissions().remove(submission);
        submission.getStudent().getSubmissions().remove(submission);
        submissionRepo.delete(submission);
    }

    private User getStudent(Long id) {
        User student = userRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Student not found: " + id));
        if (student.getRole() != Role.STUDENT) throw new ConflictException("User is not a student: " + id);
        return student;
    }
}
