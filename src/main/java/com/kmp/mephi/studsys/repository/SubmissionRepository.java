package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    boolean existsByAssignment_IdAndStudent_Id(Long assignmentId, Long studentId);
    List<Submission> findByAssignment_IdOrderBySubmittedAtDesc(Long assignmentId);
    List<Submission> findByStudent_IdOrderBySubmittedAtDesc(Long studentId);
}
