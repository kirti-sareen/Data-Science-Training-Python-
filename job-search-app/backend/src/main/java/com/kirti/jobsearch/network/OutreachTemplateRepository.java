package com.kirti.jobsearch.network;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutreachTemplateRepository extends JpaRepository<OutreachTemplate, Long> {

    List<OutreachTemplate> findByDemoOrderByNameAsc(boolean demo);

    Optional<OutreachTemplate> findByIdAndDemo(Long id, boolean demo);
}
