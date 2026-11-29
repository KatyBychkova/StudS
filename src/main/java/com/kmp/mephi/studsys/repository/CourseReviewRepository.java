package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.CourseReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    boolean existsByCourse_IdAndStudent_Id(Long courseId, Long studentId);
    List<CourseReview> findByCourse_IdOrderByCreatedAtReviewDesc(Long courseId);
    List<CourseReview> findByStudent_IdOrderByCreatedAtReviewDesc(Long studentId);
}
