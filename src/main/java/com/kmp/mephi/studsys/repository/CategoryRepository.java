package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByName(String name);
}
