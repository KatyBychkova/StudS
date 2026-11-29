package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.CourseRepository;
import com.kmp.mephi.studsys.repository.EnrollmentRepository;
import com.kmp.mephi.studsys.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepo;
    private final UserRepository userRepo;
    private final CourseRepository courseRepo;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public Enrollment enroll(Long userId, Long courseId) {
        access.requireSelfOrAdmin(userId);
        User student = getStudent(userId);
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found: " + courseId));
        if (enrollmentRepo.existsByStudent_IdAndCourse_Id(userId, courseId)) {
            throw new ConflictException("Student is already enrolled in this course");
        }
        Enrollment enrollment = Enrollment.builder()
                .student(student).course(course).status(EnrollmentStatus.ACTIVE).build();
        student.getEnrollments().add(enrollment);
        course.getEnrollments().add(enrollment);
        Enrollment saved = enrollmentRepo.save(enrollment);
        log.info("Enrolled student id={} in course id={}", userId, courseId);
        return saved;
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public void unenroll(Long userId, Long courseId) {
        access.requireSelfOrAdmin(userId);
        Enrollment enrollment = enrollmentRepo.findByStudent_IdAndCourse_Id(userId, courseId)
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));
        enrollment.getStudent().getEnrollments().remove(enrollment);
        enrollment.getCourse().getEnrollments().remove(enrollment);
        enrollmentRepo.delete(enrollment);
        log.info("Removed student id={} from course id={}", userId, courseId);
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getCourseEnrollments(Long courseId) {
        Course course = courseRepo.findById(courseId).orElseThrow(() -> new NotFoundException("Course not found: " + courseId));
        access.requireTeacher(course);
        return enrollmentRepo.findByCourse_IdOrderByEnrollDateDesc(courseId);
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getStudentEnrollments(Long studentId) {
        access.requireSelfOrAdmin(studentId);
        if (!userRepo.existsById(studentId)) throw new NotFoundException("Student not found: " + studentId);
        return enrollmentRepo.findByStudent_IdOrderByEnrollDateDesc(studentId);
    }

    private User getStudent(Long id) {
        User student = userRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Student not found: " + id));
        if (student.getRole() != Role.STUDENT) {
            throw new ConflictException("Only students can enroll in courses");
        }
        return student;
    }
}
