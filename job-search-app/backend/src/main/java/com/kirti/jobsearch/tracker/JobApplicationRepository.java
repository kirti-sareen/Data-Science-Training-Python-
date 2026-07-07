package com.kirti.jobsearch.tracker;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByDemoOrderByUpdatedAtDesc(boolean demo);

    List<JobApplication> findByDemoAndStage(boolean demo, Stage stage);

    Optional<JobApplication> findByIdAndDemo(Long id, boolean demo);

    long countByDemo(boolean demo);
}
