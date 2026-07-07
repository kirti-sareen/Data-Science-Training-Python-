package com.kirti.jobsearch.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TailoringSessionRepository extends JpaRepository<TailoringSession, Long> {

    List<TailoringSession> findByDemoOrderByCreatedAtDesc(boolean demo);

    List<TailoringSession> findByDemoAndApplicationIdOrderByCreatedAtDesc(boolean demo, Long applicationId);

    Optional<TailoringSession> findByIdAndDemo(Long id, boolean demo);
}
