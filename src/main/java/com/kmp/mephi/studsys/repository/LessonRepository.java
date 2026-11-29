package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByModule_IdOrderByIdAsc(Long moduleId);
}
