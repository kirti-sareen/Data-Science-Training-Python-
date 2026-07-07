package com.kirti.jobsearch.network;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutreachRepository extends JpaRepository<Outreach, Long> {

    List<Outreach> findByDemoOrderBySentAtDesc(boolean demo);

    Optional<Outreach> findByIdAndDemo(Long id, boolean demo);

    List<Outreach> findByContactId(Long contactId);

    long countByDemo(boolean demo);

    long countByDemoAndRepliedAtNotNull(boolean demo);
}
