package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.CourseReview;
import com.kmp.mephi.studsys.entity.Role;
import com.kmp.mephi.studsys.entity.User;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.CourseRepository;
import com.kmp.mephi.studsys.repository.CourseReviewRepository;
import com.kmp.mephi.studsys.repository.EnrollmentRepository;
import com.kmp.mephi.studsys.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final CourseReviewRepository reviewRepo;
    private final CourseRepository courseRepo;
    private final UserRepository userRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public CourseReview create(Long courseId, Long studentId, int rating, String comment) {
        access.requireSelfOrAdmin(studentId);
        if (!courseRepo.existsById(courseId)) throw new NotFoundException("Course not found: " + courseId);
        User student = userRepo.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found: " + studentId));
        if (student.getRole() != Role.STUDENT) throw new ConflictException("Only students can review courses");
        if (!enrollmentRepo.existsByStudent_IdAndCourse_Id(studentId, courseId)) {
            throw new ConflictException("Student must be enrolled before reviewing the course");
        }
        if (reviewRepo.existsByCourse_IdAndStudent_Id(courseId, studentId)) {
            throw new ConflictException("Student has already reviewed this course");
        }
        return reviewRepo.save(CourseReview.builder()
                .course(courseRepo.getReferenceById(courseId)).student(student)
                .rating(rating).comment(comment).build());
    }

    @Transactional(readOnly = true)
    public List<CourseReview> getByCourse(Long courseId) {
        if (!courseRepo.existsById(courseId)) throw new NotFoundException("Course not found: " + courseId);
        return reviewRepo.findByCourse_IdOrderByCreatedAtReviewDesc(courseId);
    }

    @Transactional(readOnly = true)
    public CourseReview get(Long id) {
        return reviewRepo.findById(id).orElseThrow(() -> new NotFoundException("Review not found: " + id));
    }

    @PreAuthorize("hasAnyRole('STUDENT','ADMIN')")
    @Transactional
    public CourseReview update(Long id, int rating, String comment) {
        CourseReview review = get(id);
        access.requireSelfOrAdmin(review.getStudent().getId());
        review.setRating(rating);
        review.setComment(comment);
        return review;
    }

    @PreAuthorize("hasAnyRole('STUDENT','ADMIN')")
    @Transactional
    public void delete(Long reviewId) {
        CourseReview review = reviewRepo.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found: " + reviewId));
        access.requireSelfOrAdmin(review.getStudent().getId());
        review.getCourse().getReviews().remove(review);
        review.getStudent().getReviews().remove(review);
        reviewRepo.delete(review);
    }
}
