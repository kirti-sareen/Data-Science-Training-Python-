package com.kirti.jobsearch.network;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContactRepository extends JpaRepository<Contact, Long> {

    List<Contact> findByDemoOrderByNameAsc(boolean demo);

    Optional<Contact> findByIdAndDemo(Long id, boolean demo);

    long countByDemo(boolean demo);
}
