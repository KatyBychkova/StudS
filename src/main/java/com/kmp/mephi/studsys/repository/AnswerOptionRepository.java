package com.kmp.mephi.studsys.repository;

import com.kmp.mephi.studsys.entity.AnswerOption;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Long> {
    List<AnswerOption> findByQuestion_IdOrderByIdAsc(Long questionId);
}
