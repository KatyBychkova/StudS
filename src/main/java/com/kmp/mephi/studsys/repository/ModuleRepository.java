package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.ModuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ModuleRepository extends JpaRepository<ModuleEntity, Long> {
    List<ModuleEntity> findByCourse_IdOrderByOrderIndexAsc(Long courseId);
}
