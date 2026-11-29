package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByStudent_IdAndCourse_Id(Long studentId, Long courseId);
    Optional<Enrollment> findByStudent_IdAndCourse_Id(Long studentId, Long courseId);
    List<Enrollment> findByCourse_IdOrderByEnrollDateDesc(Long courseId);
    List<Enrollment> findByStudent_IdOrderByEnrollDateDesc(Long studentId);
}
