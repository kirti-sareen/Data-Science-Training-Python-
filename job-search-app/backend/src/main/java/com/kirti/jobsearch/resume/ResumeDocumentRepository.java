package com.kirti.jobsearch.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeDocumentRepository extends JpaRepository<ResumeDocument, Long> {

    List<ResumeDocument> findByDemoOrderByUpdatedAtDesc(boolean demo);

    Optional<ResumeDocument> findByIdAndDemo(Long id, boolean demo);

    long countByDemo(boolean demo);
}
