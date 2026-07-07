package com.kirti.jobsearch.interview;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "prep_questions")
public class PrepQuestion {

    public enum Category { BEHAVIORAL, TECHNICAL, SYSTEM_DESIGN, COMPANY, OTHER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category = Category.BEHAVIORAL;

    @Column(nullable = false, length = 2000)
    private String question;

    /** The user's prepared answer / STAR notes. */
    @Column(length = 10000)
    private String answerNotes;

    /** Optional link to a tracked application (company-specific prep). */
    private Long applicationId;

    private String tags;

    /** 0 = never rated; otherwise last self-rating 1..5. */
    @Column(nullable = false)
    private int confidence = 0;

    @Column(nullable = false)
    private int timesPracticed = 0;

    private Instant lastPracticedAt;

    @Column(nullable = false)
    private boolean demo = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("practicedAt DESC, id DESC")
    private List<PracticeLog> practiceLogs = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswerNotes() {
        return answerNotes;
    }

    public void setAnswerNotes(String answerNotes) {
        this.answerNotes = answerNotes;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public int getConfidence() {
        return confidence;
    }

    public void setConfidence(int confidence) {
        this.confidence = confidence;
    }

    public int getTimesPracticed() {
        return timesPracticed;
    }

    public void setTimesPracticed(int timesPracticed) {
        this.timesPracticed = timesPracticed;
    }

    public Instant getLastPracticedAt() {
        return lastPracticedAt;
    }

    public void setLastPracticedAt(Instant lastPracticedAt) {
        this.lastPracticedAt = lastPracticedAt;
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

    public List<PracticeLog> getPracticeLogs() {
        return practiceLogs;
    }
}
