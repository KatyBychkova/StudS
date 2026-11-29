package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByLesson_IdOrderByDueDateAsc(Long lessonId);
}
