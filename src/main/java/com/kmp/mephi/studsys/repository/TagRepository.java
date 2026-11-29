package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, Long> {
    boolean existsByName(String name);
}
