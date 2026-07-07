package com.kirti.jobsearch.resume;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * One AI tailoring run: a base resume matched against a job description,
 * producing suggestion diffs the user accepts or rejects one by one.
 */
@Entity
@Table(name = "tailoring_sessions")
public class TailoringSession {

    public enum Engine { ANTHROPIC, OFFLINE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Loose reference into the tracker module (modular monolith boundary). */
    @Column(name = "application_id")
    private Long applicationId;

    private String applicationLabel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id")
    private ResumeDocument resume;

    @Column(nullable = false, length = 20000)
    private String jobDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Engine engine = Engine.OFFLINE;

    @Column(nullable = false)
    private boolean demo = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Suggestion> suggestions = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getApplicationLabel() {
        return applicationLabel;
    }

    public void setApplicationLabel(String applicationLabel) {
        this.applicationLabel = applicationLabel;
    }

    public ResumeDocument getResume() {
        return resume;
    }

    public void setResume(ResumeDocument resume) {
        this.resume = resume;
    }

    public String getJobDescription() {
        return jobDescription;
    }

    public void setJobDescription(String jobDescription) {
        this.jobDescription = jobDescription;
    }

    public Engine getEngine() {
        return engine;
    }

    public void setEngine(Engine engine) {
        this.engine = engine;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<Suggestion> getSuggestions() {
        return suggestions;
    }
}
