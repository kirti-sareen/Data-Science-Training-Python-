package com.kirti.jobsearch.interview;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PrepQuestionRepository extends JpaRepository<PrepQuestion, Long> {

    List<PrepQuestion> findByDemoOrderByCreatedAtDesc(boolean demo);

    Optional<PrepQuestion> findByIdAndDemo(Long id, boolean demo);

    long countByDemo(boolean demo);
}
