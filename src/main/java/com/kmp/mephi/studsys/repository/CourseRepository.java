package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByTitle(String title);
    boolean existsByTitle(String title);
    boolean existsByTeacher_Id(Long teacherId);

    @EntityGraph(attributePaths = {"category", "teacher", "tags"})
    List<Course> findAllByCategory_Name(String categoryName);

    @EntityGraph(attributePaths = {"category", "teacher", "tags"})
    List<Course> findAllByOrderByTitleAsc();

    @Query("select distinct c from Course c " +
            "join fetch c.category join fetch c.teacher " +
            "left join fetch c.modules m " +
            "where c.id = :id")
    Optional<Course> fetchGraphById(Long id);
}
